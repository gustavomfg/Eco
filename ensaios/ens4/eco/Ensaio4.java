package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio4 extends Main {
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
  double[] onda(double x,double y,int n){var r=new double[2*n];for(int i=0;i<n;i++){r[2*i]=x+i*6;r[2*i+1]=y+40*Math.sin(i/6.0);}return r;}
  String svg(){try{return Files.readString(d.resolve("desenho.svg"));}catch(Exception e){return "";}}
  boolean perto(List<Point2D> a,List<Point2D> b){if(a.size()!=b.size())return false;for(int i=0;i<a.size();i++)if(a.get(i).distance(b.get(i))>.02)return false;return true;}
  Traco tr(int i){return (Traco)quadro.formas().get(i);}
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=getParameters().getRaw().get(1);List<Runnable> p=new ArrayList<>();List<List<Point2D>> g=new ArrayList<>();
   p.add(()->{ok("quadro sem desenho abre",quadro.formas().isEmpty()&&quadro.cartoes().size()==2);
     tecla(KeyCode.P,false);ok("P escolhe o lápis e marca o botão",quadro.ferramenta.get()==Ferramenta.LAPIS&&((ToggleButton)s.getScene().getRoot().lookupAll(".toggle-button").stream().filter(n->n.getUserData()==Ferramenta.LAPIS).findFirst().get()).isSelected());
     risco(onda(340,190,40));risco(700,400,701,400);risco(800,300);risco(onda(650,500,60));
     ok("4 traços, um sobre o cartão, sem mover nem criar cartão",quadro.formas().size()==4&&quadro.cartoes().size()==2&&quadro.cartoes().getFirst().getLayoutX()==300);
     mouse(MouseEvent.MOUSE_PRESSED,900,200,2,true);mouse(MouseEvent.MOUSE_RELEASED,900,200,2,true);mouse(MouseEvent.MOUSE_CLICKED,900,200,2,true);ok("dois cliques com o lápis não criam cartão",quadro.cartoes().size()==2);
     tecla(KeyCode.Z,true);ok("Ctrl+Z tira só o último traço",quadro.formas().size()==4);
     Event.fireEvent(quadro,new ScrollEvent(ScrollEvent.SCROLL,600,300,600,300,false,false,false,false,false,false,0,200,0,200,ScrollEvent.HorizontalTextScrollUnits.NONE,0,ScrollEvent.VerticalTextScrollUnits.NONE,0,0,new PickResult(quadro,600,300)));
     risco(600,600,640,640,700,600);var u=tr(4);var c=u.localToScene(600,300);var q=u.getParent().localToScene(u.pontos().getFirst());ok("com zoom, o traço sai sob o cursor",q.distance(600,600)<.01);
     tecla(KeyCode.DIGIT0,false);});
   p.add(()->{ok("salvou sozinho em desenho.svg",svg().split("<polyline").length==6);foto("lapis.png");
     tecla(KeyCode.ESCAPE,false);ok("Esc volta à seleção",quadro.ferramenta.get()==Ferramenta.SELECIONAR);
     var t=tr(3);var a=t.pontos().get(10);risco(a.getX(),a.getY()+3,a.getX()+30,a.getY()+63);ok("arrastar move o traço (clique perto da linha)",t.isFocused()&&Math.abs(t.getLayoutX()-30)<.01&&Math.abs(t.getLayoutY()-60)<.01);
     foto("selecao.png");tecla(KeyCode.Z,true);ok("Ctrl+Z desfaz o mover",t.getLayoutX()==0);risco(a.getX(),a.getY(),a.getX()+30,a.getY()+60);
     tecla(KeyCode.DELETE,false);ok("Delete apaga o traço",quadro.formas().size()==4);((Button)s.getScene().lookup(".aviso .button")).fire();ok("botão Desfazer traz de volta",quadro.formas().size()==5&&tr(3)==t);
     // apaga cartão, risca, e o botão do aviso ainda desfaz o cartão
     ((Button)quadro.cartoes().getLast().lookup(".fechar")).fire();tecla(KeyCode.P,false);risco(100,600,200,650);((Button)s.getScene().lookup(".aviso .button")).fire();ok("aviso desfaz o cartão, não o traço seguinte",quadro.cartoes().size()==2&&quadro.formas().size()==6);
     for(int i=0;i<6;i++)g.add(tr(i).pontos());abrir(d);boolean i=quadro.formas().size()==6;for(int k=0;i&&k<6;k++)i&=perto(tr(k).pontos(),g.get(k));ok("reabrir traz os mesmos traços no lugar",i);
     setEscuro(true);exportar(new java.io.File(fotos,"lapis-export.png"));});
   p.add(()->{foto("lapis-escuro.png");setEscuro(false);try{Files.copy(d.resolve("desenho.svg"),Path.of(fotos,"d.svg"),StandardCopyOption.REPLACE_EXISTING);Files.writeString(d.resolve("desenho.svg"),"<svg><polyline points='1,2 x");abrir(d);ok("desenho estragado: abre, avisa e guarda",quadro.formas().isEmpty()&&quadro.cartoes().size()==2&&Files.list(d).anyMatch(x->x.getFileName().toString().startsWith("desenho ilegível"))&&!Files.exists(d.resolve("desenho.svg")));}catch(Exception e){ok(""+e,false);}Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(1200*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  public static void main(String[] a){launch(a);}
}
