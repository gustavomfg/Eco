package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio9 extends Main {
  Stage st; Path d; String fotos;
  void ok(String n,boolean b){System.out.println((b?"ok   ":"FALHA ")+n);}
  // Alvo escolhido pelo pick real da cena
  void mouse(javafx.event.EventType<MouseEvent> t,double x,double y,int c,boolean still){
    Node alvo=pick(st.getScene().getRoot(),x,y);
    if(t==MouseEvent.MOUSE_PRESSED) preso=alvo; else alvo=preso;
    boolean down=t!=MouseEvent.MOUSE_RELEASED&&t!=MouseEvent.MOUSE_CLICKED;
    var p=alvo.sceneToLocal(x,y);
    Event.fireEvent(alvo,new MouseEvent(st.getScene(),alvo,t,x,y,x,y,MouseButton.PRIMARY,c,shift,false,false,false,down,false,false,false,false,still,new PickResult(alvo,x,y)));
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
  double[] onda(double x,double y,int n){var r=new double[2*n];for(int i=0;i<n;i++){r[2*i]=x+i*6;r[2*i+1]=y+40*Math.sin(i/6.0);}return r;}

  boolean shift;

  String todas(){return quadro.formas().stream().map(f->((Forma)f).svg()).reduce("",String::concat);}

  List<javafx.scene.shape.Circle> bol(){return st.getScene().getRoot().lookupAll(".alca").stream().filter(n->n instanceof javafx.scene.shape.Circle).map(n->(javafx.scene.shape.Circle)n).toList();}
  boolean vis(){return bol().getFirst().getParent().isVisible();}
  void puxa(int i,double ex,double ey){var b=bol().get(i);var c=b.localToScene(b.getCenterX(),b.getCenterY());risco(c.getX()+2,c.getY()-1,c.getX()+ex*.4,c.getY()+ey*.7,c.getX()+2+ex,c.getY()-1+ey);}
  boolean em(Seta s,double a,double b,double c,double e){boolean r=s.ponta(false).distance(a,b)<.02&&s.ponta(true).distance(c,e)<.02;if(!r)System.out.println("   "+s.ponta(false)+" "+s.ponta(true));return r;}
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=getParameters().getRaw().get(1);List<Runnable> p=new ArrayList<>();
   p.add(()->{ok("sem seleção, sem bolinhas",!vis());tecla(KeyCode.A,false);risco(620,400,760,300);var a=(Seta)u();ok("seta nova já vem com as bolinhas",vis()&&a.isFocused());
     puxa(1,100,60);ok("arrastar a cabeça",em(a,620,400,860,360)&&a.isFocused());puxa(0,-50,80);ok("arrastar o começo",em(a,570,480,860,360));
     shift=true;puxa(1,-10,100);shift=false;var g=a.ponta(true).subtract(a.ponta(false));ok("Shift trava o ângulo",Math.abs(Math.toDegrees(Math.atan2(g.getY(),g.getX()))%15)<.001);tecla(KeyCode.Z,true);ok("Ctrl+Z volta",em(a,570,480,860,360));
     puxa(1,-290,120);ok("uma ponta sobre a outra não vale",em(a,570,480,860,360));
     risco(715,420,735,440);ok("arrastar pelo meio move inteira",em(a,590,500,880,380));puxa(0,10,10);tecla(KeyCode.Z,true);tecla(KeyCode.Z,true);tecla(KeyCode.Z,true);ok("desfazer em ordem: ponta, mover, ponta",em(a,620,400,860,360));
     Event.fireEvent(quadro,new ScrollEvent(ScrollEvent.SCROLL,620,400,620,400,false,false,false,false,false,false,0,277.2588722,0,277.2588722,ScrollEvent.HorizontalTextScrollUnits.NONE,0,ScrollEvent.VerticalTextScrollUnits.NONE,0,0,new PickResult(quadro,620,400)));puxa(0,40,20);ok("com zoom de 2x segue o cursor",em(a,640,410,860,360));quadro.requestFocus();tecla(KeyCode.DIGIT0,false);
     tecla(KeyCode.R,false);risco(620,150,760,250);ok("retângulo não mostra bolinhas",!vis());tecla(KeyCode.P,false);ok("com o lápis somem",!vis());tecla(KeyCode.V,false);a.requestFocus();});
   p.add(()->{foto("seta.png");String a=todas();exportar(new java.io.File(fotos,"seta-export.png"));abrir(d);ok("reabrir traz igual",a.equals(todas())&&n()==2);u().requestFocus();((Forma)quadro.formas().getFirst()).requestFocus();tecla(KeyCode.DELETE,false);ok("apagar some com as bolinhas",!vis()&&n()==1);Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(1100*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  public static void main(String[] a){launch(a);}
}
