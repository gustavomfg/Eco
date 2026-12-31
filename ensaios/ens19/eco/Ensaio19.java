package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio19 extends Main {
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


  record Ped(String metodo,String uri,Map<String,List<String>> cab,byte[] corpo){ String s(){return new String(corpo,java.nio.charset.StandardCharsets.ISO_8859_1);} String u(){return new String(corpo,java.nio.charset.StandardCharsets.UTF_8);} }
  static com.sun.net.httpserver.HttpServer srv; static final List<Ped> peds=Collections.synchronizedList(new ArrayList<>()); static volatile int http=200; static volatile String saida="{\"id\":\"777\"}"; static volatile long demora=0; static volatile boolean derruba;
  static final String TOK="SEGREDO_de-mentira"+"x".repeat(50), ID="123456789012345678", LINK="https://discord.com/api/webhooks/"+ID+"/"+TOK, TOK2="SEGREDO_outro"+"y".repeat(55);
  static java.time.Duration limite=java.time.Duration.ofSeconds(20);
  Discord discord(){return new Discord(java.net.URI.create("http://127.0.0.1:"+srv.getAddress().getPort()+"/api/v10/"),limite);}
  static void servir()throws Exception{srv=com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);srv.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());srv.createContext("/",x->{peds.add(new Ped(x.getRequestMethod(),x.getRequestURI().toString(),new TreeMap<>(x.getRequestHeaders()),x.getRequestBody().readAllBytes()));try{Thread.sleep(demora);}catch(Exception e){}if(derruba){x.close();return;}if(http==302)x.getResponseHeaders().add("Location","/fuga");var r=saida.getBytes("UTF-8");x.sendResponseHeaders(http,http==204?-1:r.length);if(http!=204)x.getResponseBody().write(r);x.close();});srv.start();}
  Path cofre=Path.of(System.getProperty("cofre"));
  String cofre(){try{return Files.readString(cofre.resolve("discord"));}catch(Exception e){return "";}}
  PainelDiscord pd(){return (PainelDiscord)raizes().stream().filter(n->n instanceof PainelDiscord).findFirst().orElse(null);}
  Pergunta pg(){return (Pergunta)raizes().stream().filter(n->n instanceof Pergunta).findFirst().orElse(null);}
  List<Node> raizes(){return ((javafx.scene.layout.StackPane)st.getScene().getRoot()).getChildren();}
  String tudo(Node n){var b=new StringBuilder();junta(n,b);return b.toString();}
  void junta(Node n,StringBuilder b){if(!n.isVisible())return;if(n instanceof Labeled l&&l.getText()!=null)b.append(l.getText()).append(" | ");else if(n instanceof ScrollPane s)junta(s.getContent(),b);else if(n instanceof TextInputControl t){if(!(t instanceof PasswordField))b.append("["+t.getText()+"] | ");}else if(n instanceof Parent p)p.getChildrenUnmodifiable().forEach(k->junta(k,b));}
  <T> void cata(Class<T> q,Node n,List<T> r){if(q.isInstance(n))r.add(q.cast(n));if(n instanceof ScrollPane s)cata(q,s.getContent(),r);else if(n instanceof Parent p)p.getChildrenUnmodifiable().forEach(k->cata(q,k,r));}
  <T> List<T> todos(Class<T> q,Node n){var r=new ArrayList<T>();cata(q,n,r);return r;}
  ButtonBase bt(String t){return todos(ButtonBase.class,pd()).stream().filter(b->b.isVisible()&&t.equals(b.getText())).findFirst().orElse(null);}
  TextArea msg(){return todos(TextArea.class,pd()).getFirst();}
  CheckBox cb(){return todos(CheckBox.class,pd()).getFirst();}
  PainelDiscord.Pacote pac(){try{var f=PainelDiscord.class.getDeclaredField("pacote");f.setAccessible(true);return (PainelDiscord.Pacote)f.get(pd());}catch(Exception e){throw new RuntimeException(e);}}
  boolean ocupado(){return raizes().stream().anyMatch(n->n.getStyleClass().contains("veu")&&!(n instanceof PainelDiscord)&&!(n instanceof Pergunta))||pd()!=null&&!seguir&&bt("Fechar")!=null&&bt("Fechar").isDisabled();}
  boolean seguir; long t0; Cartao a,b,c; Texto tx; byte[] so;
  void compartilhar(){it("Compartilhar no Discord…").fire();}
  void link(String ap,String l){var f=todos(TextField.class,pg());f.get(0).setText(ap);f.get(1).setText(l);f.get(1).requestFocus();tecla(KeyCode.ENTER,false);}
  void tela(){String t=tudo(st.getScene().getRoot());if(t.contains("SEGREDO")||t.contains(ID))ok("segredo na tela: "+t,false);}
  com.google.gson.JsonObject payload(Ped p){String s=p.u();int i=s.indexOf("\r\n\r\n")+4;return com.google.gson.JsonParser.parseString(s.substring(i,s.indexOf("\r\n--eco-",i))).getAsJsonObject();}
  byte[] arq(Ped p){String s=p.s();int i=s.indexOf("Content-Type: image/png\r\n\r\n")+27;return Arrays.copyOfRange(p.corpo,i,s.lastIndexOf("\r\n--eco-"));}
  void rec(String n,String t){String x=tudo(pd());ok(n+": "+todos(Label.class,pd()).stream().filter(l->l.isVisible()&&l.getText()!=null&&l.getText().contains(t)).map(Label::getText).findFirst().orElse("?? "+x),x.contains(t));}
  int q;
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=System.getProperty("fotos");var p=new ArrayDeque<Runnable>();
   p.add(()->{a=ct(1);b=ct(2);c=ct(3);tecla(KeyCode.T,false);clica(700,420);((TextArea)st.getScene().getFocusOwner()).setText("Prova dia 12 @everyone");quadro.requestFocus();tx=(Texto)u();compartilhar();});
   p.add(()->{ok("sem link, pede",pg()!=null&&pd()==null);var f=todos(TextField.class,pg());ok("começa no apelido; link em campo escondido",f.get(0).isFocused()&&f.get(1) instanceof PasswordField);tecla(KeyCode.TAB,false);ok("Tab vai ao link",f.get(1).isFocused());tecla(KeyCode.TAB,false);ok("e volta",f.get(0).isFocused());foto("dc-link.png");
     for(String x:new String[]{"http://discord.com/api/webhooks/"+ID+"/"+TOK,"https://discord.com.mal.com/api/webhooks/"+ID+"/"+TOK,"https://mal@discord.com/api/webhooks/"+ID+"/"+TOK,"https://discord.com:99/api/webhooks/"+ID+"/"+TOK,"https://xdiscord.com/api/webhooks/"+ID+"/"+TOK,LINK+"?thread_id=1",LINK+"/../x",LINK+"/github","https://discord.com/api/webhooks/"+ID+"/curto","https://discord.com/api/webhooks/abc/"+TOK,"oi"}){link("estudos",x);if(pg()==null||erro()==null||!erro().contains("não é um link"))ok("aceitou "+x,false);}
     ok("quebra de linha recusada",Discord.Destino.de("x",LINK+"\nX")==null);
     ok("links estranhos recusados",cofre().isEmpty());
     for(String x:new String[]{"https://ptb.discord.com/api/webhooks/","https://canary.discord.com/api/v10/webhooks/","https://discordapp.com/api/webhooks/"})ok("aceita "+x,Discord.Destino.de("x",x+ID+"/"+TOK)!=null);
     ok("toString sem segredo",!Discord.Destino.de("x",LINK).toString().contains(TOK));
     link("",LINK);ok("sem apelido: "+erro(),erro()!=null);link(LINK,LINK);ok("link no apelido: "+erro(),erro().contains("outro campo")&&todos(TextField.class,pg()).get(0).getText().isEmpty());tela();
     Files_quebra(true);link("grupo de estudos",LINK);});
   p.add(()->{ok("cofre falhou: recado, sem prévia",pd()==null&&pg()!=null&&tudo(pg()).contains("não guardou"));tela();tecla(KeyCode.ENTER,false);Files_quebra(false);compartilhar();});
   p.add(()->{link("grupo de estudos","  "+LINK+"  ");});
   p.add(()->{ok("no cofre: link e apelido",cofre().equals(LINK+"\ngrupo de estudos"));ok("prévia do quadro inteiro",pd()!=null&&tudo(pd()).contains("quadro inteiro")&&tudo(pd()).contains("Para: grupo de estudos")&&pac().itens()==0);ok("nada enviado",peds.isEmpty());ok("só imagem por padrão",tudo(pd()).contains("Nenhum: só a imagem"));tela();foto("dc-inteiro.png");
     ok("foco na mensagem",msg().isFocused());int k=quadro.cartoes().size();tecla(KeyCode.N,true);tecla(KeyCode.O,true);tecla(KeyCode.K,true);tecla(KeyCode.ENTER,false);ok("Enter e atalhos não fazem nada",pg()==null&&pd()!=null&&peds.isEmpty()&&!perg());
     tecla(KeyCode.ESCAPE,false);ok("Esc fecha",pd()==null&&quadro.isFocused());
     b.relocate(200,120);b.texto.setText("PRIVADO");clica(100,200);sclica(tx.caixa().getMinX()+20,tx.caixa().getMinY()+10);ok("dois selecionados",sel(a,tx));compartilhar();});
   p.add(()->{ok("abre direto com a seleção",pd()!=null&&tudo(pd()).contains("2 itens")&&pac().itens()==2);so=pac().png();try{Files.write(Path.of(fotos,"dc-so.png"),so);}catch(Exception e){}ok("todos visíveis de novo",b.isVisible()&&c.isVisible());msg().setText("  Olha isso  ");cb().fire();String t=tudo(pd());ok("texto exato na prévia",t.contains("Olha isso\n\nA fotossíntese é boa\n\nProva dia 12 @everyone |")&&!t.contains("PRIVADO"));foto("dc-selecao.png");
     var foto=todos(javafx.scene.image.ImageView.class,pd()).getFirst().getParent();Event.fireEvent(foto,clique(foto));});
   p.add(()->{foto("dc-grande.png");ok("ampliou",bt("Voltar")!=null);tecla(KeyCode.ENTER,false);tecla(KeyCode.ESCAPE,false);ok("Esc volta à prévia",pd()!=null&&bt("Voltar")==null&&msg().isFocused());
     String m="é".repeat(2000-pac().textos().length()-2);msg().setText(m);ok("2000 cabe",!bt("Enviar").isDisabled()&&tudo(pd()).contains("2.000 de 2.000"));msg().setText(m+"!");ok("2001 não: "+tudo(pd()).replaceAll("(?s).*(O texto tem[^|]*).*","$1"),bt("Enviar").isDisabled());foto("dc-longo.png");cb().fire();ok("sem os textos cabe",!bt("Enviar").isDisabled());cb().fire();msg().setText("Olha \"isso\"\né 😀");
     ok("nada foi enviado até aqui",peds.isEmpty());demora=400;var e=(Button)bt("Enviar");e.fire();e.fire();e.fire();ok("durante: travado, com Cancelar",bt("Cancelar")!=null&&e.isDisabled()&&msg().isDisabled());tecla(KeyCode.ESCAPE,false);ok("Esc não fecha no meio",pd()!=null);});
   p.add(()->{demora=0;rec("enviou","Enviado para grupo de estudos");ok("um pedido só",peds.size()==1);var r=peds.getFirst();System.out.println("   "+r.metodo+" "+r.uri.replace(TOK,"***").replace(ID,"***")+" "+r.cab.keySet()+" "+payload(r));
     ok("endereço",r.metodo.equals("POST")&&r.uri.equals("/api/v10/webhooks/"+ID+"/"+TOK+"?wait=true"));ok("quem: "+r.cab.get("User-agent"),r.cab.get("User-agent").equals(List.of("DiscordBot (https://github.com/gustavomfg/Eco, "+System.getProperty("versao")+")")));
     ok("texto igual ao da prévia",payload(r).get("content").getAsString().equals("Olha \"isso\"\né 😀\n\nA fotossíntese é boa\n\nProva dia 12 @everyone"));ok("sem menções",payload(r).get("allowed_mentions").toString().equals("{\"parse\":[]}"));ok("a imagem é a da prévia, byte a byte",Arrays.equals(arq(r),so)&&r.s().contains("filename=\"quadro.png\""));ok("sem nome do quadro",!r.s().contains("casa19")&&!r.u().contains("Física"));
     foto("dc-enviado.png");ok("não dá para enviar outra vez",bt("Enviar")==null&&bt("Enviado").isDisabled()&&bt("Trocar link")==null);tecla(KeyCode.ENTER,false);((Button)bt("Enviado")).fire();ok("continua um só",peds.size()==1);http=404;saida="{\"code\":10015}";bt("Apagar do Discord").fire();});
   p.add(()->{rec("apagar sem webhook","Apague a mensagem no próprio");http=500;saida="{}";bt("Apagar do Discord").fire();});
   p.add(()->{rec("apagar falhou","problema passageiro");ok("dá para insistir",!bt("Apagar do Discord").isDisabled());http=204;bt("Apagar do Discord").fire();});
   p.add(()->{rec("apagou","Mensagem apagada");var r=peds.getLast();ok("pedido de apagar",r.metodo.equals("DELETE")&&r.uri.equals("/api/v10/webhooks/"+ID+"/"+TOK+"/messages/777")&&r.cab.containsKey("User-agent"));ok("sem botão de apagar",bt("Apagar do Discord")==null);bt("Fechar").fire();ok("seleção continua",sel(a,tx));
     clica(150,790);b.requestFocus();tecla(KeyCode.DELETE,false);c.requestFocus();tecla(KeyCode.DELETE,false);quadro.requestFocus();compartilhar();});
   p.add(()->{ok("seleção não vaza: igual à foto do quadro sem os outros",Arrays.equals(so,pac().png())&&pac().itens()==0);tecla(KeyCode.ESCAPE,false);quadro.requestFocus();tecla(KeyCode.Z,true);tecla(KeyCode.Z,true);clica(100,200);ok("só um",sel(a));setEscuro(true);compartilhar();});
   p.add(()->{ok("um item",tudo(pd()).contains("1 item")&&!Arrays.equals(so,pac().png()));foto("dc-escuro.png");msg().setText("oi");});
   Object[][] es={{401,"{\"code\":50027}","Trocar link"},{404,"{\"code\":10015}","Trocar link"},{403,"nada","Trocar link"},{403,"{\"code\":40333}","bloqueou"},{429,"{\"retry_after\":3.2}","4 segundos"},{429,"x","um pouco"},{429,"{\"retry_after\":600}","10 minutos"},{413,"","grande demais"},{400,"{\"code\":220001}","fórum"},{400,"{\"code\":50035,\"message\":\"SEGREDO\"}","erro 400, 50035"},{502,"<html>","pode ter chegado"},{302,"","recusou o pedido"}};
   for(var x:es){p.add(()->{q=peds.size();http=(int)x[0];saida=(String)x[1];bt("Enviar").fire();});p.add(()->{rec("erro "+x[0],(String)x[2]);ok("   um pedido, mensagem fica, dá para enviar",peds.size()==q+1&&msg().getText().equals("oi")&&!bt("Enviar").isDisabled());tela();});}
   p.add(()->{foto("dc-erro.png");q=peds.size();http=200;saida="{}";derruba=true;bt("Enviar").fire();});
   p.add(()->{rec("conexão caiu","pode ter chegado");ok("sem repetir",peds.size()==q+1);derruba=false;
     bt("Enviar").fire();});
   p.add(()->{rec("enviado sem número","Enviado para");ok("sem número, não oferece apagar",bt("Apagar do Discord")==null);tecla(KeyCode.ESCAPE,false);compartilhar();});
   p.add(()->{q=peds.size();demora=1500;bt("Enviar").fire();bt("Cancelar").fire();rec("cancelar","pode ter chegado");ok("volta a editar",!msg().isDisabled()&&!bt("Enviar").isDisabled());demora=0;
     bt("Trocar link").fire();ok("trocar pede por cima",pg()!=null&&pd()!=null);tecla(KeyCode.ESCAPE,false);ok("desistir volta à prévia",pg()==null&&msg().isFocused()&&cofre().contains(TOK));bt("Trocar link").fire();link("outro canal","https://discord.com/api/webhooks/"+ID+"/"+TOK2);});
   p.add(()->{ok("trocou",tudo(pd()).contains("Para: outro canal")&&cofre().contains(TOK2)&&!cofre().contains(TOK)&&msg().isFocused());http=200;saida="{\"id\":\"9\"}";bt("Enviar").fire();});
   p.add(()->{ok("vai para o novo, e só imagem não tem content",peds.getLast().uri.contains(TOK2)&&!payload(peds.getLast()).has("content"));tecla(KeyCode.ESCAPE,false);st.setWidth(640);st.setHeight(520);compartilhar();});
   p.add(()->{});
   p.add(()->{foto("dc-pequena.png");var e=bt("Enviar");var r=e.localToScene(e.getLayoutBounds());ok("janela pequena: botão à vista",r.getMaxY()<=st.getScene().getHeight()&&r.getMinY()>0);
     bt("Esquecer link").fire();});
   p.add(()->{ok("esqueceu",pd()==null&&cofre().isEmpty()&&tudo(pg()).contains("apague também"));foto("dc-esqueceu.png");tecla(KeyCode.ENTER,false);compartilhar();});
   p.add(()->{ok("e pede de novo",pg()!=null&&pd()==null);tecla(KeyCode.ESCAPE,false);
     var gordo=new PainelDiscord(discord(),new PainelDiscord.Pacote(new byte[Discord.MAIOR_ARQUIVO+1],"",0),Discord.Destino.de("x",LINK),()->{},()->{},()->{});ok("imagem grande demais não vai",tudo(gordo).contains("aceita até 20 MB")&&todos(Button.class,gordo).stream().filter(x->x.getText().equals("Enviar")).allMatch(Button::isDisabled));
     try{Files.writeString(cofre.resolve("discord"),"lixo");}catch(Exception e){}compartilhar();});
   p.add(()->{ok("cofre com lixo: pede",pg()!=null&&pd()==null);link("fim",LINK);});
   p.add(()->{limite=java.time.Duration.ofMillis(300);tecla(KeyCode.ESCAPE,false);compartilhar();});
   p.add(()->{demora=1200;bt("Enviar").fire();});
   p.add(()->{rec("demorou","demorou demais");demora=0;srv.stop(0);bt("Enviar").fire();});
   p.add(()->{rec("sem internet","Nada foi feito");bt("Fechar").fire();quadro.salvar();ok("segredo fora das preferências",!pref().contains("SEGREDO")&&!pref().contains(ID)&&!pref().contains("canal"));tela();System.out.println("   "+peds.size()+" pedidos");ok("nenhum redirecionamento seguido",peds.stream().noneMatch(x->x.uri.contains("fuga")));System.out.println("ok   FIM");Platform.exit();});
   var t=new Timeline(new KeyFrame(Duration.millis(200),e->{if(ocupado()||p.isEmpty())return;try{p.poll().run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));t.setCycleCount(-1);t.play();}
  boolean perg(){return st.getScene().lookup(".perguntas").isVisible();}
  void Files_quebra(boolean q){try{var f=cofre.resolve("quebrado");if(q)Files.writeString(f,"");else Files.delete(f);}catch(Exception e){throw new RuntimeException(e);}}
  MouseEvent clique(Node n){return new MouseEvent(n,n,MouseEvent.MOUSE_CLICKED,5,5,5,5,MouseButton.PRIMARY,1,false,false,false,false,false,false,false,false,false,true,null);}
  public static void main(String[] a){try{servir();}catch(Exception e){throw new RuntimeException(e);}launch(a);}
}
