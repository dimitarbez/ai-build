package com.example.aibuild.architect;
import com.google.gson.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

/** Optional single, small, constrained call. The model never supplies coordinates, blocks or commands. */
public final class BriefPlanner {
    private final String key,model; private final HttpClient http;
    public BriefPlanner(String key,String model){this.key=key;this.model=model;http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();}
    public boolean configured(){return key!=null&&!key.isBlank()&&key.length()>=20&&!key.contains("PUT_YOUR")&&!key.contains("REPLACE");}
    public Design plan(String prompt) throws Exception {
        if(!configured())throw new IllegalStateException("AI interpretation is not configured.");
        var gson=new Gson();
        var schema=Map.of("type","object","required",List.of("family","style","garden"),"additionalProperties",false,"properties",Map.of(
          "family",Map.of("type","string","enum",List.of("FORT","COTTAGE","WATCHTOWER","WINTER_VILLAGE","PRISON","MUNICIPALITY","SEASIDE_VILLA","UNSUPPORTED")),
          "style",Map.of("type","string","enum",List.of("MEDIEVAL","ALPINE","DESERT","TUSCAN")),
          "garden",Map.of("type","boolean")));
        var payload=Map.of("model",model,"instructions","Classify this Minecraft architectural brief. Reject projects outside the supported building families. Select the closest requested palette; default MEDIEVAL; garden only if requested. No coordinates.","input",prompt,"max_output_tokens",160,"text",Map.of("format",Map.of("type","json_schema","name","brief","strict",true,"schema",schema)));
        var request=HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/responses")).timeout(Duration.ofSeconds(8)).header("Authorization","Bearer "+key).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(gson.toJson(payload))).build();
        var response=http.send(request,HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()!=200||response.body().length()>64000)throw new IllegalStateException("AI interpretation unavailable.");
        for(var output:JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonArray("output")){
          if(!output.getAsJsonObject().has("content"))continue;
          for(var content:output.getAsJsonObject().getAsJsonArray("content")){
            var item=content.getAsJsonObject(); if(!item.has("text"))continue;
            return decode(prompt,item.get("text").getAsString());
          }
        }
        throw new IllegalStateException("No supported structured brief returned.");
    }
    public static Design decode(String prompt,String json){
        var b=JsonParser.parseString(json).getAsJsonObject();
        if(!b.keySet().equals(Set.of("family","style","garden"))||!b.get("garden").getAsJsonPrimitive().isBoolean())throw new IllegalArgumentException("Invalid architectural brief.");
        String f=b.get("family").getAsString();
        if(f.equals("UNSUPPORTED"))throw new IllegalArgumentException("That design is outside the current fort, cottage, seaside villa, watchtower, town hall, prison and Christmas village families.");
        return Design.parse(prompt,Design.Kind.valueOf(f),Design.Style.valueOf(b.get("style").getAsString()),b.get("garden").getAsBoolean());
    }
}
