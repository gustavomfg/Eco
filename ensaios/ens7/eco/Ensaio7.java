package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio7 extends Main {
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
  Node mold(){return st.getScene().lookup(".moldura").getParent();}
  // puxa a alça (dx,dy) da forma selecionada por (ex,ey) pixels de tela, em vários passos
  void puxa(int dx,int dy,double ex,double ey){var b=((javafx.scene.shape.Rectangle)st.getScene().lookup(".moldura"));var l=b.getLayoutBounds();double w=b.getWidth(),h=b.getHeight();double x=b.getX()+w*(dx+1)/2+(dx==0?w*.2:0),y=b.getY()+h*(dy+1)/2+(dy==0?h*.2:0);var c=b.localToScene(x,y);risco(c.getX(),c.getY(),c.getX()+ex*.4,c.getY()+ey*.7,c.getX()+ex,c.getY()+ey);}
  boolean cx(Forma f,double x,double y,double w,double h){var c=f.caixa();boolean r=Math.abs(c.getMinX()-x)<.02&&Math.abs(c.getMinY()-y)<.02&&Math.abs(c.getWidth()-w)<.02&&Math.abs(c.getHeight()-h)<.02;if(!r)System.out.println("   caixa "+c);return r;}
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=getParameters().getRaw().get(1);List<Runnable> p=new ArrayList<>();
   p.add(()->{ok("sem seleção, sem moldura",!mold().isVisible());tecla(KeyCode.R,false);risco(650,150,850,250);var r=u();ok("retângulo novo já vem com a moldura",mold().isVisible());
     puxa(1,1,50,30);ok("canto de baixo à direita",cx(r,650,150,250,130)&&r.isFocused());puxa(-1,-1,-20,-10);ok("canto de cima à esquerda, oposto parado",cx(r,630,140,270,140));puxa(1,0,30,99);ok("lado só mexe na largura",cx(r,630,140,300,140));puxa(0,-1,99,-40);ok("lado de cima só na altura",cx(r,630,100,300,180));
     puxa(1,1,-900,-900);ok("não vira do avesso",cx(r,630,100,6,6));tecla(KeyCode.Z,true);ok("Ctrl+Z",cx(r,630,100,300,180));shift=true;puxa(1,1,150,0);shift=false;ok("Shift mantém a proporção",cx(r,630,100,450,270));tecla(KeyCode.Z,true);
     risco(630,150,640,170);ok("a borda ainda move",cx(r,640,120,300,180));puxa(1,1,10,10);tecla(KeyCode.Z,true);tecla(KeyCode.Z,true);ok("desfazer redimensionar e depois mover",cx(r,630,100,300,180));
     Event.fireEvent(quadro,new ScrollEvent(ScrollEvent.SCROLL,630,100,630,100,false,false,false,false,false,false,0,277.2588722,0,277.2588722,ScrollEvent.HorizontalTextScrollUnits.NONE,0,ScrollEvent.VerticalTextScrollUnits.NONE,0,0,new PickResult(quadro,630,100)));
     puxa(1,1,-40,-20);ok("com zoom de 2x segue o cursor",cx(r,630,100,280,170));quadro.requestFocus();tecla(KeyCode.DIGIT0,false);tecla(KeyCode.Z,true);
     quadro.pincel=new Pincel(5,Pincel.Ponta.CALIGRAFICA);tecla(KeyCode.P,false);risco(onda(100,450,30));tecla(KeyCode.V,false);var t=(Traco)u();var a=t.pontos();t.requestFocus();var c=t.caixa();puxa(1,1,100,60);ok("traço caligráfico estica",cx(t,c.getMinX(),c.getMinY(),c.getWidth()+100,c.getHeight()+60)&&t.pontos().size()==a.size());
     puxa(1,1,-900,-900);tecla(KeyCode.Z,true);tecla(KeyCode.Z,true);ok("encolher ao mínimo e desfazer não deforma",perto(t.pontos(),a));t.requestFocus();puxa(1,0,120,0);
     quadro.pincel=Pincel.PADRAO;tecla(KeyCode.P,false);risco(400,500,400,560,400,620);tecla(KeyCode.V,false);var v=u();v.requestFocus();puxa(1,1,50,40);ok("traço reto: só estica no comprimento",cx(v,400,500,0,160));
     tecla(KeyCode.P,false);risco(450,600);tecla(KeyCode.V,false);u().requestFocus();ok("ponto não tem moldura",!mold().isVisible());
     tecla(KeyCode.A,false);risco(480,600,560,540);ok("seta ainda sem moldura",!mold().isVisible()&&u().isFocused());
     tecla(KeyCode.T,false);mouse(MouseEvent.MOUSE_PRESSED,620,420,1,true);mouse(MouseEvent.MOUSE_RELEASED,620,420,1,true);campo().setText("Fotossíntese\nde perto");ok("editando não tem moldura",!mold().isVisible());});
   p.add(()->{quadro.requestFocus();var t=(Texto)u();t.requestFocus();});
   p.add(()->{var t=(Texto)u();var c=t.caixa();puxa(1,1,c.getWidth(),c.getHeight());var n=t.caixa();ok("texto: canto dobra a letra ("+c.getHeight()+" → "+n.getHeight()+")",Math.abs(n.getHeight()/c.getHeight()-2)<.05&&t.svg().contains("font-size=\"40.0\"")&&Math.abs(n.getMinX()-c.getMinX())<.01);
     tecla(KeyCode.Z,true);ok("Ctrl+Z volta a letra",t.svg().contains("font-size=\"20.0\""));puxa(1,1,c.getWidth(),c.getHeight());puxa(-1,-1,900,900);ok("letra tem mínimo",t.svg().contains("font-size=\"8.0\""));tecla(KeyCode.Z,true);});
   p.add(()->{foto("moldura-texto.png");((Forma)quadro.formas().get(1)).requestFocus();foto("moldura-traco.png");var t=(Texto)u();t.editar();});
   p.add(()->{foto("moldura-edita.png");quadro.requestFocus();String a=todas();abrir(d);ok("reabrir traz tudo igual",a.replaceAll(" d=\"[^\"]*\"","").equals(todas().replaceAll(" d=\"[^\"]*\"",""))&&n()==6);
     ((Forma)quadro.formas().getFirst()).requestFocus();setEscuro(true);foto("moldura-escuro.png");exportar(new java.io.File(fotos,"moldura-export.png"));Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(1100*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  boolean perto(List<Point2D> a,List<Point2D> b){if(a.size()!=b.size())return false;for(int i=0;i<a.size();i++)if(a.get(i).distance(b.get(i))>.001)return false;return true;}
  public static void main(String[] a){launch(a);}
}
