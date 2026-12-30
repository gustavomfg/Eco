package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio5 extends Main {
  Stage st; Path d; String fotos;
  void ok(String n,boolean b){System.out.println((b?"ok   ":"FALHA ")+n);}
  // Alvo escolhido pelo pick real da cena
  void mouse(javafx.event.EventType<MouseEvent> t,double x,double y,int c,boolean still){
    Node alvo=pick(st.getScene().getRoot(),x,y);
    if(t==MouseEvent.MOUSE_PRESSED) preso=alvo; else alvo=preso;
    boolean down=t!=MouseEvent.MOUSE_RELEASED&&t!=MouseEvent.MOUSE_CLICKED;
    var p=alvo.sceneToLocal(x,y);
    Event.fireEvent(alvo,new MouseEvent(st.getScene(),alvo,t,x,y,x,y,MouseButton.PRIMARY,c,false,false,false,false,down,false,false,false,false,still,new PickResult(alvo,x,y)));
  }
  Node preso;
  Node pick(Node n,double sx,double sy){ // maior filho no topo que contém o ponto
    if(!n.isVisible()||n.isMouseTransparent())return null;
    var l=n.sceneToLocal(sx,sy);
    if(n instanceof Parent p){var f=p.getChildrenUnmodifiable();for(int i=f.size()-1;i>=0;i--){Node r=pick(f.get(i),sx,sy);if(r!=null)return r;}}
    return !(n instanceof Group)&&n.contains(l)&&!(n instanceof javafx.scene.layout.Pane pp&&!pp.isPickOnBounds()&&pp.getBackground()==null)?n:null;
  }
  void tecla(KeyCode k,boolean ctrl){Node f=st.getScene().getFocusOwner();Event.fireEvent(f,new KeyEvent(KeyEvent.KEY_PRESSED,"","",k,false,ctrl,false,false));}
  void foto(String n){try{var i=st.getScene().snapshot(null);int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(fotos,n));}catch(Exception e){throw new RuntimeException(e);}}

  void risco(double... p){mouse(MouseEvent.MOUSE_PRESSED,p[0],p[1],1,true);for(int i=2;i<p.length;i+=2)mouse(MouseEvent.MOUSE_DRAGGED,p[i],p[i+1],1,false);mouse(MouseEvent.MOUSE_RELEASED,p[p.length-2],p[p.length-1],1,false);}

  String svg(){try{return Files.readString(d.resolve("desenho.svg"));}catch(Exception e){return "";}}
  Forma u(){return (Forma)quadro.formas().getLast();} int n(){return quadro.formas().size();}
  TextArea campo(){return (TextArea)st.getScene().getFocusOwner();}
  void clica(double x,double y,int c){mouse(MouseEvent.MOUSE_PRESSED,x,y,c,true);mouse(MouseEvent.MOUSE_RELEASED,x,y,c,true);if(preso.getScene()!=null)mouse(MouseEvent.MOUSE_CLICKED,x,y,c,true);}
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=getParameters().getRaw().get(1);List<Runnable> p=new ArrayList<>();
   p.add(()->{tecla(KeyCode.R,false);risco(900,350,800,300,650,150);ok("retângulo, puxado de baixo para cima",u().svg().contains("x=\"650.00\" y=\"150.00\" width=\"250.00\" height=\"200.00\""));
     ok("volta à seleção com ele selecionado",quadro.ferramenta.get()==Ferramenta.SELECIONAR&&u().isFocused());
     var r=u();risco(775,151,785,171);ok("mover pela borda",r.getLayoutX()==10&&r.getLayoutY()==20);
     quadro.requestFocus();clica(775,250,1);ok("clique no miolo não pega o retângulo",!r.isFocused());
     tecla(KeyCode.A,false);risco(430,300,500,400,640,420);ok("seta",u() instanceof Seta&&n()==2);
     tecla(KeyCode.A,false);risco(200,500);ok("clique sem arrastar não cria seta",n()==2);risco(200,500,120,440);tecla(KeyCode.DELETE,false);ok("Delete apaga e avisa",n()==2&&((Label)s.getScene().lookup(".aviso .label")).getText().equals("Seta apagada"));tecla(KeyCode.Z,true);ok("Ctrl+Z traz a seta",n()==3);
     tecla(KeyCode.T,false);clica(690,230,1);ok("1º clique põe em edição",s.getScene().getFocusOwner() instanceof TextArea);});
   p.add(()->{clica(690,230,2);System.out.println("alvo do 2º: "+preso+" foco="+s.getScene().getFocusOwner());ok("texto entra em edição; clique duplo não cria cartão",campo() !=null&&quadro.cartoes().size()==2&&n()==4);
     campo().setText("Fase clara & <escura>\n\n  recuo: \u0000ação");});
   p.add(()->{foto("editando.png");ok("salva enquanto digita",svg().contains("Fase clara &amp; &lt;escura&gt;")&&svg().contains("ação"));
     campo().requestFocus();tecla(KeyCode.ESCAPE,false);ok("Esc termina e seleciona",u().isFocused());foto("formas.png");
     var t=(Texto)u();clica(700,232,2);ok("dois cliques editam de novo",s.getScene().getFocusOwner() instanceof TextArea);campo().setText("outro");quadro.requestFocus();tecla(KeyCode.Z,true);ok("Ctrl+Z desfaz a edição",t.conteudo().startsWith("Fase"));
     t.editar();campo().setText(" ");quadro.requestFocus();ok("texto esvaziado sai",n()==3);tecla(KeyCode.Z,true);ok("e o Ctrl+Z traz com o conteúdo",n()==4&&t.conteudo().startsWith("Fase"));
     tecla(KeyCode.T,false);clica(100,700,1);tecla(KeyCode.ESCAPE,false);ok("texto novo vazio não fica",n()==4);
     String a=quadro.formas().stream().map(f->((Forma)f).svg()).reduce("",String::concat);abrir(d);String b=quadro.formas().stream().map(f->((Forma)f).svg()).reduce("",String::concat);ok("reabrir traz tudo igual",a.equals(b)&&n()==4);
     setEscuro(true);exportar(new java.io.File(fotos,"formas-export.png"));setEscuro(false);
     try{Files.copy(d.resolve("desenho.svg"),Path.of(fotos,"formas.svg"),StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){ok(""+e,false);}
     for(int i=0;i<4;i++)tecla(KeyCode.Z,true);Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(1500*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  public static void main(String[] a){launch(a);}
}
