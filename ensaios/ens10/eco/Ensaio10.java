package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio10 extends Main {
  Stage st; Path d; String fotos;
  void ok(String n,boolean b){System.out.println((b?"ok   ":"FALHA ")+n);}
  // Alvo escolhido pelo pick real da cena
  void mouse(javafx.event.EventType<MouseEvent> t,double x,double y,int c,boolean still){
    Node alvo=pick(st.getScene().getRoot(),x,y);
    if(t==MouseEvent.MOUSE_PRESSED) preso=alvo; else alvo=preso;
    boolean down=t!=MouseEvent.MOUSE_RELEASED&&t!=MouseEvent.MOUSE_CLICKED;
    var p=alvo.sceneToLocal(x,y);
    Event.fireEvent(alvo,new MouseEvent(st.getScene(),alvo,t,x,y,x,y,MouseButton.PRIMARY,c,shift,ctrl,false,false,down,false,false,false,false,still,new PickResult(alvo,x,y)));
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
  boolean ctrl;

  Cartao ct(int i){return (Cartao)quadro.cartoes().stream().filter(n->((Cartao)n).nome.equals("cartao-"+i+".md")).findFirst().orElse(null);}
  Seta s(int i){return (Seta)quadro.formas().stream().filter(n->n instanceof Seta).toList().get(i);}
  void seta(double... p){tecla(KeyCode.A,false);risco(p);}
  void cartao(Cartao c,double dx,double dy){risco(c.getLayoutX()+60,c.getLayoutY()+12,c.getLayoutX()+60+dx*.5,c.getLayoutY()+12+dy*.5,c.getLayoutX()+60+dx,c.getLayoutY()+12+dy);}
  boolean liga(Seta s,Object a,Object b){return (s.ancora(false)==null?null:s.ancora(false).alvo())==a&&(s.ancora(true)==null?null:s.ancora(true).alvo())==b;}
  // a ponta está encostada na borda da caixa do alvo
  boolean borda(Seta s,boolean fim){var c=((Alvo)s.ancora(fim).alvo());var b=c.caixa();var p=s.ponta(fim);double m=c.folga()+6;double dx=Math.max(b.getMinX()-p.getX(),p.getX()-b.getMaxX()),dy=Math.max(b.getMinY()-p.getY(),p.getY()-b.getMaxY());boolean r=Math.abs(Math.max(dx,dy)-m)<.05;if(!r)System.out.println("   ponta "+p+" caixa "+b);return r;}
  Node real(){return st.getScene().lookup(".realce");}
  Forma ret;
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=getParameters().getRaw().get(1);List<Runnable> p=new ArrayList<>();
   p.add(()->{var c1=ct(1);cartao(ct(2),0,0);
     tecla(KeyCode.R,false);risco(750,500,900,600);ret=u();
     tecla(KeyCode.A,false);mouse(MouseEvent.MOUSE_PRESSED,430,220,1,true);mouse(MouseEvent.MOUSE_DRAGGED,600,400,1,false);ok("longe de tudo, sem destaque",!real().isVisible());mouse(MouseEvent.MOUSE_DRAGGED,820,550,1,false);ok("destaca o alvo ao passar",real().isVisible());mouse(MouseEvent.MOUSE_RELEASED,820,550,1,false);
     var a=s(0);ok("gruda do cartão ao retângulo",liga(a,c1,ret)&&!real().isVisible());ok("para na borda dos dois",borda(a,false)&&borda(a,true));
     var antes=a.ponta(false);cartao(c1,-100,60);ok("mover o cartão leva a seta",c1.getLayoutX()==200&&antes.distance(a.ponta(false))>50&&borda(a,false)&&borda(a,true));
     ret.requestFocus();risco(750,520,790,470);ok("mover o retângulo leva a seta",ret.getLayoutX()==40&&borda(a,true)&&borda(a,false));tecla(KeyCode.Z,true);ok("Ctrl+Z do retângulo traz a seta junto",ret.getLayoutX()==0&&borda(a,true));
     var e0=a.estado();ret.ajuste().caber(new BoundingBox(750,500,300,200));ok("redimensionar também",borda(a,true)&&!e0.equals(a.estado()));ret.ajuste().caber(new BoundingBox(750,500,150,100));
     // apagar e desfazer o cartão
     c1.requestFocus();var e1=a.estado();tecla(KeyCode.DELETE,false);ok("apagar o cartão deixa a seta parada",a.estado().equals(e1)&&!a.svg().contains("data-inicio"));
     ret.requestFocus();risco(750,520,760,530);ok("e a outra ponta ainda acompanha",borda(a,true));tecla(KeyCode.Z,true);tecla(KeyCode.Z,true);
     ok("Ctrl+Z do cartão regruda",ct(1)==c1&&liga(a,c1,ret)&&a.svg().contains("data-inicio"));cartao(c1,30,0);ok("e volta a acompanhar",borda(a,false));cartao(c1,-30,0);
     // apagar o retângulo e desfazer
     ret.requestFocus();tecla(KeyCode.DELETE,false);tecla(KeyCode.Z,true);ret.requestFocus();risco(750,520,760,500);ok("retângulo apagado e desfeito regruda",borda(a,true));tecla(KeyCode.Z,true);
     // seta: soltar a ponta, ctrl, mover inteira
     a.requestFocus();var g=a.ponta(true);risco(g.getX(),g.getY(),650,650,600,690);ok("puxar a ponta para o vazio solta",liga(a,c1,null)&&a.ponta(true).distance(600,690)<.1&&borda(a,false));tecla(KeyCode.Z,true);ok("Ctrl+Z gruda de novo",liga(a,c1,ret)&&borda(a,true));
     var e2=a.estado();var m=a.ponta(false).midpoint(a.ponta(true));risco(m.getX(),m.getY(),m.getX()+1,m.getY()+1);ok("esbarrão de 1 pixel não solta",liga(a,c1,ret));tecla(KeyCode.Z,true);ok("e desfaz exato",a.estado().equals(e2));
     risco(m.getX(),m.getY(),m.getX()+20,m.getY()-150);ok("arrastar a seta inteira para longe solta",liga(a,null,null));tecla(KeyCode.Z,true);ok("Ctrl+Z regruda as duas",liga(a,c1,ret));
     ctrl=true;seta(620,150,700,300,820,550);ctrl=false;ok("Ctrl não deixa grudar",liga(s(1),null,null)&&s(1).ponta(true).distance(820,550)<.01);tecla(KeyCode.Z,true);
     seta(770,520,800,560,880,580);ok("seta dentro do retângulo: longe da borda não gruda no próprio",liga(s(1),null,null));tecla(KeyCode.Z,true);
     quadro.pincel=Pincel.PADRAO;tecla(KeyCode.P,false);risco(100,600,200,560,300,600,300,700,200,740,100,700,100,600);tecla(KeyCode.V,false);var t=u();
     seta(600,650,400,650,200,650);ok("dentro de um círculo à mão não gruda",liga(s(1),null,null));tecla(KeyCode.Z,true);seta(600,650,400,650,304,650);ok("na linha dele, gruda",liga(s(1),null,t));
     t.requestFocus();risco(150,580,150,560);ok("e acompanha o risco",Math.abs(s(1).ponta(true).getY()-630)<.5);});
   p.add(()->{s(0).requestFocus();foto("gruda.png");quadro.requestFocus();quadro.salvar();String x=svg();ok("salva as ligações",x.contains(" cartao:cartao-1.md\"")&&x.contains(" #f"));String a=todas();abrir(d);String b=todas();String z="-?[0-9]+\\.[0-9]+";var ma=java.util.regex.Pattern.compile(z).matcher(a);var mb=java.util.regex.Pattern.compile(z).matcher(b);double maior=0;while(ma.find()&&mb.find()){maior=Math.max(maior,Math.abs(Double.parseDouble(ma.group())-Double.parseDouble(mb.group())));}System.out.println("ANTES "+a.replaceAll(" (d|points)=\"[^\"]*\"","").replace("/>","/>\n")+"DEPOIS "+b.replaceAll(" (d|points)=\"[^\"]*\"","").replace("/>","/>\n"));System.out.println("maior diferença "+maior+", mesma estrutura "+a.replaceAll(z,"#").equals(b.replaceAll(z,"#")));ok("reabrir traz igual e ligado",a.replaceAll(z,"#").equals(b.replaceAll(z,"#"))&&maior<0.011&&s(0).ancora(false).alvo()==ct(1)&&s(0).ancora(true).alvo() instanceof Retangulo&&s(1).ancora(true).alvo() instanceof Traco);
     cartao(ct(1),40,30);ok("depois de reabrir, acompanha",borda(s(0),false));});
   p.add(()->{quadro.salvar();try{long t0=Files.getLastModifiedTime(d.resolve("desenho.svg")).toMillis();abrir(d);Files.move(d.resolve("cartao-1.md"),d.resolve("x.txt"));abrir(d);ok("cartão sumido do disco: seta solta no lugar",s(0).ancora(false)==null&&s(0).ancora(true)!=null);Files.move(d.resolve("x.txt"),d.resolve("cartao-1.md"));T0=t0;abrir(d);}catch(Exception e){ok(""+e,false);}});
   p.add(()->{try{ok("só abrir não regrava o desenho",Files.getLastModifiedTime(d.resolve("desenho.svg")).toMillis()==T0);}catch(Exception e){ok(""+e,false);}exportar(new java.io.File(fotos,"gruda-export.png"));Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(1300*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  long T0;
  public static void main(String[] a){launch(a);}
}
