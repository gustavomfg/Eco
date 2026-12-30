package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio11 extends Main {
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
  boolean cx(Alvo f,double x,double y,double w,double h){var c=f.caixa();boolean r=Math.abs(c.getMinX()-x)<.02&&Math.abs(c.getMinY()-y)<.02&&Math.abs(c.getWidth()-w)<.02&&Math.abs(c.getHeight()-h)<.02;if(!r)System.out.println("   caixa "+c);return r;}

  Cartao ct(int i){return (Cartao)quadro.cartoes().stream().filter(n->((Cartao)n).nome.equals("cartao-"+i+".md")).findFirst().orElse(null);}
  String pos(){try{return Files.readString(d.resolve("posicoes.properties"));}catch(Exception e){return "";}}
  void barra(Cartao c,double dx,double dy){double x=c.getLayoutX()+60,y=c.getLayoutY()+12;risco(x,y,x+dx*.5,y+dy*.5,x+dx,y+dy);}
  void zoom(double x,double y,double dl){Event.fireEvent(quadro,new ScrollEvent(ScrollEvent.SCROLL,x,y,x,y,false,false,false,false,false,false,0,dl,0,dl,ScrollEvent.HorizontalTextScrollUnits.NONE,0,ScrollEvent.VerticalTextScrollUnits.NONE,0,0,new PickResult(quadro,x,y)));}
  double X,Y; String t0;
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=getParameters().getRaw().get(1);List<Runnable> p=new ArrayList<>();
   p.add(()->{quadro.requestFocus();var c=ct(1);X=c.getLayoutX();Y=c.getLayoutY();ok("posição antiga, sem tamanho, abre no padrão",cx(c,X,Y,260,170)&&!mold().isVisible());
     c.requestFocus();ok("cartão selecionado tem moldura",mold().isVisible());puxa(1,1,80,50);ok("canto",cx(c,X,Y,340,220)&&c.getWidth()==340&&c.getHeight()==220);ok("grava o tamanho",pos().contains("cartao-1.md="+X+","+Y+",340.0,220.0"));
     puxa(-1,-1,40,20);ok("canto oposto parado",cx(c,X+40,Y+20,300,200));puxa(1,0,30,99);ok("lado",cx(c,X+40,Y+20,330,200));puxa(-1,-1,900,900);ok("para no mínimo sem andar",cx(c,X+250,Y+150,120,70));
     tecla(KeyCode.Z,true);ok("Ctrl+Z",cx(c,X+40,Y+20,330,200));barra(c,30,10);ok("mover mantém o tamanho",cx(c,X+70,Y+30,330,200));tecla(KeyCode.Z,true);ok("Ctrl+Z desfaz mover o cartão",cx(c,X+40,Y+20,330,200)&&pos().contains((X+40)+","+(Y+20)+",330.0,200.0"));
     shift=true;puxa(1,1,165,0);shift=false;ok("Shift mantém a proporção",cx(c,X+40,Y+20,495,300));tecla(KeyCode.Z,true);
     c.texto.requestFocus();ok("escrevendo, a moldura fica",mold().isVisible());String t=c.texto.getText();puxa(1,1,20,20);tecla(KeyCode.Z,true);ok("Ctrl+Z depois de puxar desfaz o tamanho, não o texto",cx(c,X+40,Y+20,330,200)&&c.texto.getText().equals(t));
     zoom(X+40,Y+20,277.2588722);puxa(1,1,-40,-20);ok("com zoom de 2x segue o cursor",cx(c,X+40,Y+20,310,190));quadro.requestFocus();tecla(KeyCode.DIGIT0,false);ok("sem seleção, some",!mold().isVisible());
     // seta grudada
     tecla(KeyCode.A,false);risco(760,650,600,500,c.caixa().getMaxX()-10,c.caixa().getMaxY()-10);var a=(Seta)u();ok("seta gruda no cartão redimensionado",a.ancora(true)!=null&&a.ancora(true).alvo()==c);
     var f=a.ponta(true);c.requestFocus();puxa(1,1,60,60);var b=c.caixa();var g=a.ponta(true);double m=Math.max(Math.max(b.getMinX()-g.getX(),g.getX()-b.getMaxX()),Math.max(b.getMinY()-g.getY(),g.getY()-b.getMaxY()));ok("a seta acompanha o tamanho",f.distance(g)>20&&Math.abs(m-6)<.05);
     c.requestFocus();tecla(KeyCode.DELETE,false);ok("apagar esconde a moldura",!mold().isVisible()&&ct(1)==null);tecla(KeyCode.Z,true);ok("e volta com o tamanho",cx(ct(1),X+40,Y+20,370,250)&&pos().contains(",370.0,250.0"));});
   p.add(()->{ct(1).requestFocus();foto("cartao.png");quadro.salvar();abrir(d);ok("reabrir traz o tamanho",cx(ct(1),X+40,Y+20,370,250));ok("e a seta não se mexe",((Seta)u()).ancora(true)!=null&&!((Seta)u()).seguir());exportar(new java.io.File(fotos,"cartao-export.png"));
     quadro.requestFocus();tecla(KeyCode.P,false);ct(1).texto.requestFocus();foto("lapis-cartao.png");});
   p.add(()->{try{Files.writeString(d.resolve("posicoes.properties"),"cartao-1.md=300,120,NaN,5\n");abrir(d);ok("tamanho inválido no arquivo não quebra",ct(1)!=null&&ct(1).caixa().getWidth()==260);Files.writeString(d.resolve("posicoes.properties"),"cartao-1.md=300,120,-9,1e9\n");abrir(d);ok("nem absurdo",cx(ct(1),300,120,120,5000));}catch(Exception e){ok(""+e,false);}Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(1200*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  public static void main(String[] a){launch(a);}
}
