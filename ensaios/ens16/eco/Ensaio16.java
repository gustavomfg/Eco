package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio16 extends Main {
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

  Path eco=Path.of(System.getProperty("user.home"),"Eco");
  MenuButton mb(){return (MenuButton)st.getScene().lookup(".lateral .menu-button");}
  MenuItem it(String t){return st.getScene().getRoot().lookupAll(".lateral .menu-button").stream().flatMap(m->((MenuButton)m).getItems().stream()).filter(i->t.equals(i.getText())).findFirst().orElse(null);}
  List<String> lista(){var r=new ArrayList<String>();for(var i:mb().getItems()){if(!(i instanceof RadioMenuItem q))break;r.add((q.isSelected()?"*":"")+q.getText());}return r;}
  Node painel(){return st.getScene().lookup(".veu .painel");} TextField cp(){return (TextField)st.getScene().getFocusOwner();}
  String erro(){var l=(Label)st.getScene().lookup(".erro");return l.isVisible()?l.getText():null;}
  String pref(){try{return Files.readString(Path.of(System.getenv("XDG_CONFIG_HOME"),"eco/eco.properties"));}catch(Exception e){return "";}}
  Path posse(){return eco;}

  String aviso(){return ((Label)st.getScene().lookup(".aviso .label")).getText();}
  String le(String n){try{return Files.readString(d.resolve(n));}catch(Exception e){return null;}}
  boolean existe(String n){return Files.exists(eco.resolve(n));}

  void clica(double x,double y){mouse(MouseEvent.MOUSE_PRESSED,x,y,1,true);mouse(MouseEvent.MOUSE_RELEASED,x,y,1,true);mouse(MouseEvent.MOUSE_CLICKED,x,y,1,true);}
  void sclica(double x,double y){shift=true;clica(x,y);shift=false;}
  void laco(double... p){shift=true;risco(p);shift=false;}
  boolean sel(Object... a){var r=quadro.selecionados();boolean b=new HashSet<Object>(r).equals(new HashSet<Object>(List.of(a)))&&r.size()==a.length;if(!b)System.out.println("   selecionados "+r);return b;}
  int marcas(){return (int)st.getScene().getRoot().lookupAll(".marca").size();}
  boolean em(Alvo a,double x,double y){var c=a.caixa();boolean r=Math.abs(c.getMinX()-x)<.02&&Math.abs(c.getMinY()-y)<.02;if(!r)System.out.println("   caixa "+c);return r;}
  boolean borda(Seta s,boolean fim){var c=s.ancora(fim).alvo();var b=c.caixa();var p=s.ponta(fim);double m=c.folga()+6;double dx=Math.max(b.getMinX()-p.getX(),p.getX()-b.getMaxX()),dy=Math.max(b.getMinY()-p.getY(),p.getY()-b.getMaxY());return Math.abs(Math.max(dx,dy)-m)<.05;}
  Cartao a,b,c; Forma ret,fora; Seta s1; Texto tx; String antes;
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=System.getProperty("fotos");List<Runnable> p=new ArrayList<>();
   p.add(()->{a=ct(1);b=ct(2);c=ct(3);tecla(KeyCode.R,false);risco(700,120,850,220);ret=u();tecla(KeyCode.A,false);risco(200,200,450,170,690,170);s1=(Seta)u();
     tecla(KeyCode.T,false);clica(720,420);((TextArea)st.getScene().getFocusOwner()).setText("Texto solto");quadro.requestFocus();tx=(Texto)u();ok("preparo",s1.ancora(false).alvo()==a&&s1.ancora(true).alvo()==ret&&quadro.cartoes().size()==3);});
   p.add(()->{sclica(150,170);ok("Shift+clique no texto do primeiro seleciona",sel(a)&&mold().isVisible()&&marcas()==0);sclica(150,450);ok("o segundo junta",sel(a,b)&&marcas()==2&&!mold().isVisible()&&quadro.isFocused());sclica(720,425);ok("texto solto entra",sel(a,b,tx));sclica(150,450);ok("de novo tira",sel(a,tx));sclica(720,425);ok("sobrando um, volta ao normal",sel(a)&&a.isFocused()&&marcas()==0);sclica(150,170);ok("e nenhum",sel()&&quadro.isFocused());
     clica(150,170);ok("clique simples ainda escreve",a.texto.isFocused());sclica(150,450);ok("escrevendo num, Shift+clique em outro junta",sel(a,b));clica(1100,700);ok("clique no vazio limpa",sel()&&marcas()==0);
     a.texto.requestFocus();sclica(160,170);ok("Shift+clique no texto que se escreve não mexe",a.texto.isFocused()&&sel(a));quadro.requestFocus();});
   p.add(()->{shift=true;mouse(MouseEvent.MOUSE_PRESSED,40,60,1,true);mouse(MouseEvent.MOUSE_DRAGGED,300,300,1,false);foto("laco.png");mouse(MouseEvent.MOUSE_DRAGGED,740,480,1,false);mouse(MouseEvent.MOUSE_RELEASED,740,480,1,false);shift=false;
     ok("laço pega o que toca",sel(a,b,ret,s1,tx));ok("e some ao soltar",!st.getScene().lookup(".laco").isVisible());foto("grupo.png");
     laco(1000,650,1190,790);ok("laço no vazio mantém",sel(a,b,ret,s1,tx));clica(1100,760);laco(720,140,800,200);ok("dentro de um retângulo não pega ele",sel());laco(710,410,730,440);ok("laço em um só",sel(tx)&&tx.isFocused());
     // mover
     laco(40,60,740,480);antes=todas()+a.caixa()+b.caixa();var pf=s1.ponta(false);double ax=a.caixa().getMinX(),ay=a.caixa().getMinY(),rx=ret.caixa().getMinX(),ry=ret.caixa().getMinY(),lx=tx.caixa().getMinX(),ly=tx.caixa().getMinY();
     risco(a.getLayoutX()+60,a.getLayoutY()+12,a.getLayoutX()+90,a.getLayoutY()+40,a.getLayoutX()+110,a.getLayoutY()+42);ok("arrastar um leva todos",em(a,ax+50,ay+30)&&em(ret,rx+50,ry+30)&&em(tx,lx+50,ly+30)&&s1.ponta(false).distance(pf.add(50,30))<.05&&borda(s1,true));ok("grupo continua",sel(a,b,ret,s1,tx));
     tecla(KeyCode.Z,true);ok("um Ctrl+Z volta todos",(todas()+a.caixa()+b.caixa()).equals(antes));ok("posição gravada",le("posicoes.properties").contains("cartao-1.md="+ax+","+ay));
     // apagar
     tecla(KeyCode.DELETE,false);ok("apaga juntos: "+aviso(),aviso().equals("5 itens apagados")&&quadro.cartoes().size()==1&&n()==0&&!existeD("cartao-1.md"));tecla(KeyCode.Z,true);ok("um Ctrl+Z traz todos, na ordem e selecionados",todas().equals(antes.substring(0,todas().length()))&&quadro.cartoes().size()==3&&sel(a,b,ret,s1,tx)&&existeD("cartao-1.md")&&s1.ancora(false).alvo()==a);
     clica(a.getLayoutX()+60,a.getLayoutY()+12);ok("clique em um do grupo fica só com ele",sel(a)&&a.isFocused()&&marcas()==0);});
   p.add(()->{ // seta grudada em algo fora do grupo
     clica(1100,760);sclica(150,170);sclica(ret.caixa().getMinX(),160);ok("cartão e retângulo",sel(a,ret));var e0=s1.estado();risco(a.getLayoutX()+60,a.getLayoutY()+12,a.getLayoutX()+60,a.getLayoutY()+60,a.getLayoutX()+80,a.getLayoutY()+72);ok("seta fora do grupo acompanha",borda(s1,false)&&borda(s1,true)&&!e0.equals(s1.estado()));tecla(KeyCode.Z,true);ok("e volta",s1.estado().inicio().distance(e0.inicio())<.02);
     clica(1100,760);sclica(b.getLayoutX()+50,b.getLayoutY()+80);var m=s1.ponta(false).midpoint(s1.ponta(true));sclica(m.getX(),m.getY());ok("cartão e seta",sel(b,s1));risco(b.getLayoutX()+60,b.getLayoutY()+12,b.getLayoutX()+60,b.getLayoutY()+50,b.getLayoutX()+100,b.getLayoutY()+42);ok("seta presa a quem não se moveu fica",s1.estado().inicio().distance(e0.inicio())<.02&&s1.ancora(false).alvo()==a);tecla(KeyCode.Z,true);
     // zoom e arrastar o quadro
     Event.fireEvent(quadro,new ScrollEvent(ScrollEvent.SCROLL,0,0,0,0,false,false,false,false,false,false,0,-277.2588722,0,-277.2588722,ScrollEvent.HorizontalTextScrollUnits.NONE,0,ScrollEvent.VerticalTextScrollUnits.NONE,0,0,new PickResult(quadro,0,0)));
     double bx=b.caixa().getMinX(),by=b.caixa().getMinY();risco((bx+60)/2,(by+12)/2,(bx+60)/2+20,(by+12)/2+10);ok("com zoom de 0,5 segue o cursor",em(b,bx+40,by+20));tecla(KeyCode.Z,true);risco(1100,700,1000,600);ok("arrastar o quadro mantém o grupo",sel(b,s1)&&marcas()==2);tecla(KeyCode.DIGIT0,false);
     var img=quadro.imagem(List.of());ok("exportar não tira a seleção",sel(b,s1));exportar(new java.io.File(fotos,"grupo-export.png"));tecla(KeyCode.ESCAPE,false);ok("Esc limpa",sel());
     sclica(150,170);sclica(150,450);tecla(KeyCode.P,false);ok("pegar o lápis limpa",sel()&&marcas()==0);tecla(KeyCode.V,false);
     sclica(b.getLayoutX()+50,b.getLayoutY()+80);sclica(tx.caixa().getMinX()+20,tx.caixa().getMinY()+10);clica(tx.caixa().getMinX()+20,tx.caixa().getMinY()+10);ok("clique no texto solto do grupo",sel(tx)&&tx.isFocused());
     sclica(150,170);Platform.runLater(()->{});var x=(Button)a.lookup(".fechar");x.fire();ok("× de um do grupo apaga só ele",ct(1)==null&&sel(tx)&&tx.isFocused()&&marcas()==0&&mold().isVisible());System.out.println("   depois do ×: "+quadro.selecionados().size()+" selecionado, marcas "+marcas());tecla(KeyCode.Z,true);ok("volta",ct(1)!=null);
     c.requestFocus();shift=true;puxa(1,1,100,0);shift=false;ok("Shift nas alças ainda é proporção",sel(c)&&c.caixa().getWidth()>300);Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(900*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  boolean existeD(String n){return Files.exists(d.resolve(n));}
  public static void main(String[] a){launch(a);}
}
