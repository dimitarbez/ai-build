package com.example.aibuild.architect;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FreeformPlannerTest {
    private static final Fixture EXAMPLE=new Fixture("""
        {"operations":[
          {"shape":"shell","from":[1,0,1],"to":[7,6,7],"material":"prismarine_bricks"},
          {"shape":"clear","from":[4,1,1],"to":[4,2,1],"material":"air"},
          {"shape":"fill","from":[4,2,4],"to":[4,2,4],"material":"lantern"}
        ]}
        """);
    private record Fixture(String json){}
    private static final FreeformPlanner.Dims D=new FreeformPlanner.Dims(9,9,8);

    @Test void extractsDimensionsAndPreservesOrdinaryNumbersInBrief(){
        var r=FreeformPlanner.Request.parse("lighthouse with 2 balconies 19×23×24");
        assertEquals("lighthouse with 2 balconies",r.brief());
        assertEquals(new FreeformPlanner.Dims(19,23,24),r.dims());
        assertEquals(new FreeformPlanner.Dims(21,21,16),FreeformPlanner.Request.parse("a lighthouse").dims());
        for(String s:List.of("","9x9x8","house 42x20x12","house 9x9x8 8x8x8","house -9x9x8","house 9x9"))
            assertThrows(IllegalArgumentException.class,()->FreeformPlanner.Request.parse(s),s);
    }
    @Test void originalHollowGeometryHasAnOpeningAndFurnitureInLayerOrder(){
        var cells=FreeformPlanner.compile(D,EXAMPLE.json());
        assertTrue(cells.contains(new Blueprint.Cell(4,2,4,"lantern")));
        assertTrue(cells.contains(new Blueprint.Cell(2,6,2,"prismarine_bricks")));
        assertFalse(cells.stream().anyMatch(c->c.x()==4&&c.z()==1&&c.y()>=1&&c.y()<=2));
        assertFalse(cells.stream().anyMatch(c->c.x()==3&&c.z()==3&&c.y()==2));
        for(int i=1;i<cells.size();i++)assertTrue(cells.get(i-1).y()<=cells.get(i).y());
    }
    @Test void rejectsUnsafeInvalidAndUnboundedModelResponses(){
        for(String bad:List.of(EXAMPLE.json().replace("lantern","tnt"),
            EXAMPLE.json().replace("lantern","command_block"),
            EXAMPLE.json().replace("[7,6,7]","[9,6,7]"),
            EXAMPLE.json().replace("[7,6,7]","[0,6,7]"),
            EXAMPLE.json().replace("[7,6,7]","[7.0,6,7]"),
            EXAMPLE.json().replace("[7,6,7]","[7,6]"),
            EXAMPLE.json().replace("\"air\"","\"glass\""),
            "{\"operations\":[]}",
            "{\"operations\":["+String.join(",",Collections.nCopies(161,"{}"))+"]}")){
            var ex=assertThrows(IllegalArgumentException.class,()->FreeformPlanner.compile(D,bad));
            assertTrue(ex.getMessage().endsWith("No blocks changed."));
        }
    }
    @Test void doesNotBuildFromAnIncompleteResponse(){
        assertThrows(IllegalArgumentException.class,()->FreeformPlanner.decodeResponse(D,"{\"status\":\"incomplete\"}"));
    }
    @Test void httpRoundTripUsesStructuredOutputAndRejectsErrorsAndHugeBodies() throws Exception {
        var incoming=new AtomicReference<String>();
        var code=new java.util.concurrent.atomic.AtomicInteger(200);
        var response=new AtomicReference<String>(new Gson().toJson(Map.of("status","completed","output",
            List.of(Map.of("type","message","content",List.of(Map.of("type","output_text","text",EXAMPLE.json())))))));
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/v1/responses",ex->{
            incoming.set(new String(ex.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
            byte[] data=response.get().getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(code.get(),data.length);
            try(var stream=ex.getResponseBody()){stream.write(data);}
        });
        server.start();
        try{
            var endpoint=URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/v1/responses");
            var p=new FreeformPlanner("synthetic-test-key-not-real","mock-model",endpoint);
            var req=FreeformPlanner.Request.parse("a one-off seaside observatory 9x9x8");
            assertEquals(FreeformPlanner.compile(D,EXAMPLE.json()),p.plan(req));
            assertTrue(incoming.get().contains("seaside observatory"));
            assertTrue(incoming.get().contains("\"type\":\"json_schema\""));
            assertTrue(incoming.get().contains("\"store\":false"));
            code.set(429);
            assertTrue(assertThrows(IllegalArgumentException.class,()->p.plan(req)).getMessage().contains("quota"));
            code.set(200);response.set("x".repeat(FreeformPlanner.MAX_RESPONSE_BYTES+1));
            assertThrows(ExecutionException.class,()->p.plan(req));
        }finally{server.stop(0);}
    }
}
