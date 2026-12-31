package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio18 extends Main {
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
   TextField cp(){return (TextField)st.getScene().getFocusOwner();}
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

  Formatado fm(Cartao c){return (Formatado)c.lookup(".formatado");} boolean vis(Cartao c){return fm(c).isVisible()&&c.texto.getOpacity()==0;}
  String visto(Cartao c){var b=new StringBuilder();fm(c).getContent().lookupAll(".trecho").forEach(n->b.append(((javafx.scene.text.Text)n).getText()));return b.toString();}
  String neg(Cartao c){var b=new StringBuilder();fm(c).getContent().lookupAll(".negrito").forEach(n->{var t=(javafx.scene.text.Text)n;b.append(t.getText()).append(t.getFont().getStyle().contains("Bold")||t.getStroke()!=null&&t.getStrokeWidth()>.5&&t.getStroke().equals(t.getFill())?"":"(SEM NEGRITO)").append('|');});return b.toString();}
  javafx.scene.shape.Path gr(Cartao c){return (javafx.scene.shape.Path)fm(c).getContent().lookup(".grifo");}
  boolean avista(Cartao c){var g=gr(c);if(g.getElements().isEmpty())return false;var a=g.localToScene(g.getBoundsInLocal());var v=fm(c).localToScene(fm(c).getBoundsInLocal());return a.getMinY()>=v.getMinY()-1&&a.getMaxY()<=v.getMaxY()+1&&a.getMaxX()<=v.getMaxX()+1;}
  Consulta.Citacao cit(Cartao c,String t){var m=Consulta.achar(c.texto.getText(),t);return m==null?null:new Consulta.Citacao(1,new Consulta.Fonte(c,c.texto.getText()),m.group());}
  void grifo(Cartao c,String t,String cru){st.getScene().getRoot().layout();var k=cit(c,t);boolean f=k!=null&&quadro.mostrarFonte(k,0);ok("grifo \""+t+"\" -> \""+c.texto.getSelectedText().replace("\n","/")+"\"",f&&c.texto.getSelectedText().equals(cru)&&vis(c)&&avista(c));}
  // ponto da cena no meio da letra i do que está à vista
  Point2D letra(Cartao c,String t){int i=visto(c).indexOf(t);var fl=(javafx.scene.text.TextFlow)fm(c).getContent().lookupAll(".trecho").iterator().next().getParent();var p=new javafx.scene.shape.Path(fl.getRangeShape(i,i+1,false));var b=p.getLayoutBounds();return fl.localToScene(b.getMinX()+1.5,b.getCenterY());}
  Cartao a,b,c,v,s; byte[] cru(int i){try{return Files.readAllBytes(d.resolve("cartao-"+i+".md"));}catch(Exception e){return null;}}
  Map<Integer,byte[]> antes=new HashMap<>();
  void exp(String n){exportar(new java.io.File(fotos,n));}
  public void start(Stage st0)throws java.io.IOException{super.start(st0);st=st0;d=Path.of(getParameters().getRaw().get(0));fotos=System.getProperty("fotos");var p=new ArrayDeque<Runnable>();
   p.add(()->{for(int i=1;i<=5;i++)antes.put(i,cru(i));a=ct(1);b=ct(2);c=ct(3);v=ct(4);s=ct(5);
     ok("formatado: "+visto(a).replace("\n","/"),vis(a)&&visto(a).equals("Fotossíntese\nUsa luz, água e CO₂ do ar.\nSubtítulo\n2 ** 3 ** 4 e #hashtag\n```\n# comentário **x**\n```"));
     ok("negrito: "+neg(a).replace("\n","/"),neg(a).equals("Fotossíntese\n|água e CO₂|Subtítulo\n|"));
     ok("vazio com a dica",!vis(v)&&v.texto.getOpacity()==1&&"Escreva aqui…".equals(v.texto.getPromptText()));ok("sem marcas, o campo de sempre",!vis(s));
     ok("longo rola e não vaza",((Region2)()->fm(b).getHeight()<=b.getHeight()-26).t()&&fm(b).lookupAll(".scroll-bar").stream().anyMatch(n->n instanceof ScrollBar r&&r.isVisible()));foto("md-claro.png");});
   p.add(()->{grifo(a,"fotossíntese","Fotossíntese");});
   p.add(()->{foto("md-grifo-titulo.png");grifo(a,"água","água");grifo(a,"luz, **água e CO₂** do","luz, **água e CO₂** do");});
   p.add(()->{foto("md-grifo-negrito.png");grifo(a,"usa luz, água e co₂ do ar","Usa luz, **água e CO₂** do ar");grifo(a,"Fotossíntese Usa luz","Fotossíntese\nUsa luz");grifo(a,"CO₂ do ar. Subtítulo","CO₂** do ar.\n## Subtítulo");ok("citação falsa continua fora",Consulta.achar(a.texto.getText(),"água e sal")==null);
     grifo(b,"fim importante","**fim importante**".substring(2,16));ok("rolou",fm(b).getVvalue()>.5);});
   p.add(()->{foto("md-grifo-fim.png");grifo(b,"linha 2 comum","linha 2 comum");ok("voltou",fm(b).getVvalue()<.5);
     grifo(a,"água","água");tecla(KeyCode.DIGIT0,false);clica(1,790);ok("clicar no fundo mantém o grifo, como no campo",avista(a)&&a.texto.getSelectedText().equals("água"));
     var q=letra(a,"do ar");clica(q.getX(),q.getY());ok("clicar edita, cru, cursor no lugar: "+a.texto.getCaretPosition(),a.texto.isFocused()&&!vis(a)&&a.texto.getOpacity()==1&&a.texto.getText().startsWith("# F")&&a.texto.getCaretPosition()==a.texto.getText().indexOf("do ar"));ok("e o grifo sumiu",a.texto.getSelectedText().isEmpty());});
   p.add(()->{foto("md-editando.png");tecla(KeyCode.ESCAPE,false);ok("Esc volta ao formatado",a.isFocused()&&vis(a)&&gr(a).getElements().isEmpty());
     clica(a.getLayoutX()+200,a.getLayoutY()+a.getHeight()-6);ok("clique no vazio embaixo: fim",a.texto.isFocused()&&a.texto.getCaretPosition()==a.texto.getLength());a.texto.appendText(" **novo**");quadro.requestFocus();ok("editou e formatou",vis(a)&&neg(a).endsWith("novo|")==false&&visto(a).endsWith("**novo**"));
     a.texto.setText(a.texto.getText().replace(" **novo**",""));quadro.requestFocus();
     var q=letra(a,"luz");risco(q.getX(),q.getY(),q.getX()+3,q.getY()+1,q.getX()+60,q.getY()+1);ok("arrastar seleciona: "+a.texto.getSelectedText(),a.texto.getSelection().getLength()>0&&a.texto.isFocused());a.texto.deselect();quadro.requestFocus();
     q=letra(a,"luz");sclica(q.getX(),q.getY());ok("Shift+clique seleciona sem editar",sel(a)&&!a.texto.isFocused()&&vis(a));var z=letra(c,"meio");sclica(z.getX(),z.getY());ok("Shift+clique junta",sel(a,c)&&vis(a)&&vis(c));foto("md-grupo.png");
     clica(z.getX(),z.getY());ok("clicar no texto do grupo edita",c.texto.isFocused()&&sel(c));quadro.requestFocus();
     double x=c.getLayoutX();barra(c,30,20);ok("arrastar pela barra",Math.abs(c.getLayoutX()-x-30)<.1&&vis(c));barra(c,-30,-20);});
   p.add(()->{quadro.requestFocus();var q=letra(b,"linha 2");double z=quadro.cartoes().getFirst().getParent().localToScene(1,0).getX()-quadro.cartoes().getFirst().getParent().localToScene(0,0).getX();zoom(q.getX(),q.getY(),40);double z2=quadro.cartoes().getFirst().getParent().localToScene(1,0).getX()-quadro.cartoes().getFirst().getParent().localToScene(0,0).getX();ok("roda do mouse mexe no quadro",z2>z);tecla(KeyCode.DIGIT0,false);
     fm(b).setVvalue(1);b.texto.requestFocus();b.texto.end();});
   p.add(()->{quadro.requestFocus();ok("sair da edição no fim mantém a rolagem: "+fm(b).getVvalue(),fm(b).getVvalue()>.8);b.texto.setText(b.texto.getText());b.texto.positionCaret(0);
     a.texto.requestFocus();exp("md-exp-claro.png");ok("exportou formatado",vis(a));a.texto.requestFocus();ok("e dá para editar de novo",!vis(a));quadro.requestFocus();setEscuro(true);});
   p.add(()->{grifo(a,"água","água");foto("md-escuro.png");exp("md-exp-escuro.png");
     quadro.salvar();boolean ig=true;for(int i=1;i<=5;i++)ig&=Arrays.equals(antes.get(i),cru(i));ok("arquivos iguais byte a byte",ig);
     var f=quadro.trechos().stream().map(Leiame.Trecho::texto).toList();ok("README recebe o cru",f.contains(a.texto.getText())&&a.texto.getText().contains("**água"));quadro.requestFocus();tecla(KeyCode.DIGIT0,false);clica(a.getLayoutX()+60,a.getLayoutY()+12);ok("IA recebe o cru",quadro.textosSelecionados().size()==1&&quadro.textosSelecionados().get(0).texto().equals(a.texto.getText()));
     tecla(KeyCode.DELETE,false);ok("apagou",ct(1)==null);quadro.requestFocus();tecla(KeyCode.Z,true);ok("desfazer traz formatado",ct(1)!=null&&vis(ct(1)));Platform.exit();});
   var t=new Timeline(new KeyFrame(Duration.millis(350),e->{try{p.poll().run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));t.setCycleCount(-1);t.play();}
  interface Region2{boolean t();}
  public static void main(String[] a){launch(a);}
}
