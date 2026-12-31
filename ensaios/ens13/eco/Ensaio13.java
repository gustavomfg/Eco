package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio13 extends Main {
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
  Leiame.Trecho t(double x,double y,String s){return new Leiame.Trecho(new BoundingBox(x,y,260,170),s,true);}
  String m(String s){String r=Leiame.montar("q",List.of(t(0,0,s)));return r.substring(r.indexOf("quadro.png)\n\n")+13);}
  void eq(String n,String a,String b){ok(n,a.equals(b));if(!a.equals(b))System.out.println("   ["+a.replace("\n","\\n")+"]\n   ["+b.replace("\n","\\n")+"]");}
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=System.getProperty("fotos");List<Runnable> p=new ArrayList<>();
   p.add(()->{eq("quebras de linha ficam",m("a\nb\n\nc"),"a  \nb\n\nc\n");eq("títulos descem um nível",m("# T\n###### seis\n#tag"),"## T  \n###### seis  \n#tag\n");eq("código intacto",m("```sh\n# não é título\nls\n```\nfim"),"```sh\n# não é título\nls\n```\nfim\n");eq("bloco aberto é fechado",m("~~~\n# x"),"~~~\n# x\n~~~\n");eq("crases na linha não abrem bloco",m("```a``` b\n# T"),"```a``` b  \n## T\n");eq("linhas vazias das pontas saem, recuo fica",m("\n \n    recuo\n\n"),"    recuo\n");
     String o=Leiame.montar("a_b*[c]",List.of(t(300,20,"dois"),t(600,900,"quatro"),t(0,0,"um"),t(0,400,"três"),t(0,600,"  ")));ok("ordem de leitura",o.indexOf("um")<o.indexOf("dois")&&o.indexOf("dois")<o.indexOf("três")&&o.indexOf("três")<o.indexOf("quatro"));ok("nome escapado",o.contains("# a\\_b\\*\\[c\\]\n"));ok("vazio não deixa linha dobrada",o.split("---",-1).length==4);
     tecla(KeyCode.T,false);mouse(MouseEvent.MOUSE_PRESSED,320,70,1,true);mouse(MouseEvent.MOUSE_RELEASED,320,70,1,true);((TextArea)st.getScene().getFocusOwner()).setText("Aula de biologia");quadro.requestFocus();it("Exportar README").fire();
     String r=le("README.md");System.out.println(r.replaceAll("(?m)^","   |"));ok("gravou os dois",r!=null&&Files.exists(d.resolve("quadro.png")));System.out.println("   "+aviso());ok("tem os textos na ordem",r.indexOf("Aula de biologia")>0&&r.indexOf("Aula de biologia")<r.indexOf("## Fotossíntese")&&r.contains("Longe daqui"));
     int c=quadro.cartoes().size();abrir(d);ok("o README não vira cartão",quadro.cartoes().size()==c);});
   p.add(()->{ct(1).texto.setText("mudou");it("Exportar README").fire();ok("exportar de novo atualiza",le("README.md").contains("mudou")&&le("cartao-1.md").equals("mudou"));
     try{Files.writeString(d.resolve("README.md"),"# Meu\n");it("Exportar README").fire();ok("README de outro não é tocado: "+aviso(),le("README.md").equals("# Meu\n"));int c=quadro.cartoes().size();abrir(d);ok("e continua sendo cartão",quadro.cartoes().size()==c+1);
       Files.delete(d.resolve("README.md"));abrir(d);it("Exportar README").fire();ok("nem uma quadro.png alheia: "+aviso(),le("README.md")==null);Files.createDirectory(eco.resolve("vazio"));}catch(Exception e){ok(""+e,false);}
     foto("aviso-readme.png");abrir(eco.resolve("vazio"));it("Exportar README").fire();ok("vazio só avisa",aviso().equals("O quadro está vazio")&&!existe("vazio/README.md"));Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(1000*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  public static void main(String[] a){launch(a);}
}
