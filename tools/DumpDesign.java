import com.example.aibuild.architect.*;
/** Emits actual compiler output as x y z block_state TSV, in placement order. */
public class DumpDesign { public static void main(String[] a){
  Blueprint b=Blueprint.compile(Design.parse(String.join(" ",a),null,null,null));
  for(var p:b.cells())System.out.printf("%d\t%d\t%d\t%s%n",p.x(),p.y(),p.z(),p.data());
}}
