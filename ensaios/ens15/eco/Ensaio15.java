package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio15 extends Main {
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

  Path g=Path.of(System.getProperty("ghf"));
  void modo(String m){try{Files.writeString(g.resolve("contas/modo"),m);}catch(Exception e){throw new RuntimeException(e);}}
  String cmd(Path onde,String... c){try{var p=new ProcessBuilder(c).directory(onde.toFile()).redirectErrorStream(true).start();var s=new String(p.getInputStream().readAllBytes());int k=p.waitFor();return k==0?s.strip():"ERRO "+s;}catch(Exception e){return ""+e;}}
  String noGit(String... c){var l=new ArrayList<>(List.of("git","--git-dir="+g.resolve("contas/fulana/fisica.git")));l.addAll(List.of(c));return cmd(g,l.toArray(String[]::new));}
  String chamadas(){try{return Files.readString(g.resolve("contas/chamadas"));}catch(Exception e){return "";}}
  boolean ocupado(){var v=st.getScene().lookup(".veu");return v!=null&&v.lookup(".button")==null;}
  String painelTexto(){var p=painel();if(p==null)return "(sem painel)";var b=new StringBuilder();p.lookupAll(".label").forEach(n->{if(n.isVisible())b.append(((Label)n).getText()).append("\n");});return b.toString();}
  void enviar(){it("Enviar para o GitHub…").fire();} void puxar(){it("Puxar do GitHub").fire();}
  void diz(String n,String t){ok(n+": "+painelTexto().replace("\n"," / "),painelTexto().contains(t));tecla(KeyCode.ENTER,false);}
  Path outro=g.resolve("contas/outro");
  void outroMaquina(String arq,String txt){if(!Files.exists(outro))cmd(g,"git","clone","-q",g.resolve("contas/fulana/fisica.git").toString(),outro.toString());cmd(outro,"git","pull","-q");try{Files.writeString(outro.resolve(arq),txt);}catch(Exception e){}cmd(outro,"git","add","-A");String r=cmd(outro,"git","-c","commit.gpgsign=false","commit","-qm","x")+cmd(outro,"git","push","-q");if(!r.isEmpty())System.out.println("   outro: "+r);}
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=System.getProperty("fotos");var p=new ArrayDeque<Runnable>();var gh=g.resolve("bin/gh");
   p.add(()->{quadro.requestFocus();puxar();});p.add(()->diz("puxar antes de enviar","ainda não está no GitHub"));
   p.add(()->{try{Files.move(gh,g.resolve("bin/x"));}catch(Exception e){}enviar();});p.add(()->{foto("gh-falta.png");diz("sem o gh","Falta o programa gh");ok("Enter fecha o recado",painel()==null);try{Files.move(g.resolve("bin/x"),gh);}catch(Exception e){}modo("semlogin");enviar();});
   p.add(()->{diz("sem login","gh auth login");modo("vencido");enviar();});p.add(()->{diz("login vencido","venceu");modo("fora");enviar();});p.add(()->{diz("sem internet","Confira a internet");modo("ok");enviar();});
   p.add(()->{foto("gh-confirma.png");String t=painelTexto();System.out.println(t.replaceAll("(?m)^","   |"));ok("mostra a lista e o que fica",t.contains("cartao-1.md — # Fotossíntese")&&t.contains("privado")&&t.contains("Fica só aqui: .env, lixeira, prova.pdf"));ok("sugere o nome",cp().getText().equals("fisica-2"));tecla(KeyCode.ESCAPE,false);ok("Esc não cria nada",!Files.exists(d.resolve(".git"))&&!Files.exists(d.resolve(".gitignore"))&&!Files.exists(d.resolve("README.md"))&&!chamadas().contains("create"));enviar();});
   p.add(()->{cp().setText("com espaço");tecla(KeyCode.ENTER,false);});p.add(()->{ok("nome ruim: "+erro(),erro()!=null&&cp().getText().equals("com espaço"));cp().setText("ocupado");tecla(KeyCode.ENTER,false);});
   p.add(()->{ok("nome em uso: "+erro(),erro()!=null&&erro().contains("Já existe"));try{Files.writeString(g.resolve("contas/visibilidade"),"PUBLIC");}catch(Exception e){}cp().setText("fisica");tecla(KeyCode.ENTER,false);ok("cobre a tela enquanto trabalha",ocupado());tecla(KeyCode.N,true);});
   p.add(()->{diz("se não estiver privado, não envia","não está privado");ok("nada subiu",noGit("branch").isEmpty());try{Files.writeString(g.resolve("contas/visibilidade"),"PRIVATE");}catch(Exception e){}enviar();});
   p.add(()->{ok("confirma de novo, sem criar outro",painelTexto().contains("https://github.com/fulana/fisica")&&!(st.getScene().getFocusOwner() instanceof TextField));tecla(KeyCode.ENTER,false);});
   p.add(()->{foto("gh-enviado.png");diz("enviado","repositório privado");String l=noGit("-c","core.quotepath=false","ls-tree","-r","--name-only","main");System.out.println("   "+l.replace("\n"," "));ok("subiu só o que é do quadro",l.equals(".gitignore\nREADME.md\ncartao-1.md\ncartao-2.md\nposicoes.properties\nquadro.png")||l.equals(".gitignore\nREADME.md\ncartao-1.md\ncartao-2.md\ndesenho.svg\nposicoes.properties\nquadro.png"));ok("autor sem o e-mail verdadeiro",noGit("log","-1","--format=%ae %ce","main").equals("42+fulana@users.noreply.github.com 42+fulana@users.noreply.github.com"));ok("privado",chamadas().contains("repo create fulana/fisica --private"));ok("não pede token",!chamadas().contains("token")&&!chamadas().contains("auth"));enviar();});
   p.add(()->{ok("sem novidade: "+aviso(),painel()==null&&aviso().contains("já está com tudo"));ct(1).texto.setText("daqui");enviar();});
   p.add(()->{ok("segundo envio direto: "+aviso(),painel()==null&&noGit("show","main:cartao-1.md").equals("daqui")&&noGit("show","main:README.md").contains("daqui"));puxar();});
   p.add(()->{ok("nada novo: "+aviso(),aviso().contains("Nada novo"));outroMaquina("cartao-9.md","de longe");puxar();});
   p.add(()->{ok("puxou: "+aviso(),ct(9)!=null&&ct(9).texto.getText().equals("de longe")&&!existe("Física 2 (do GitHub)"));outroMaquina("cartao-1.md","mudou lá");ct(1).texto.setText("mudou aqui");enviar();});
   p.add(()->{diz("envio com novidade lá","Puxar do GitHub");ok("não passou por cima",noGit("show","main:cartao-1.md").equals("mudou lá"));puxar();});
   p.add(()->{foto("gh-separado.png");diz("mudou nos dois lados","Física 2 (do GitHub)");ok("o daqui ficou",ct(1).texto.getText().equals("mudou aqui")&&le("cartao-1.md").equals("mudou aqui"));try{ok("e o de lá está separado",Files.readString(eco.resolve("Física 2 (do GitHub)/cartao-1.md")).equals("mudou lá")&&!existe("Física 2 (do GitHub)/.git")&&lista().contains("Física 2 (do GitHub)"));}catch(Exception e){ok(""+e,false);}enviar();});
   p.add(()->{ok("depois envia o daqui: "+aviso(),noGit("show","main:cartao-1.md").equals("mudou aqui"));ok("lixeira e .env intactos e fora",le(".env").startsWith("CHAVE")&&le("lixeira/velho.md")!=null&&!noGit("log","--all","--name-only","--format=").matches("(?s).*(lixeira|\\.env|prova).*"));
     renomear("Física");quadro.requestFocus();ct(1).texto.setText("nome novo");enviar();});
   p.add(()->{ok("renomear o quadro não perde a ligação",noGit("show","main:README.md").contains("# Física\n")&&noGit("show","main:cartao-1.md").equals("nome novo"));
     try{var a=eco.resolve("alheio");Files.createDirectories(a);Files.writeString(a.resolve("n.md"),"x");cmd(a,"git","init","-q");abrir(a);}catch(Exception e){ok(""+e,false);}enviar();});
   p.add(()->{diz("repositório alheio não é tocado","não foi feito pelo Eco");ok("nenhum arquivo novo nele",!existe("alheio/.gitignore")&&!existe("alheio/README.md"));Platform.exit();});
   var t=new Timeline(new KeyFrame(Duration.millis(150),e->{if(ocupado()||p.isEmpty())return;try{p.poll().run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));t.setCycleCount(-1);t.play();}
  public static void main(String[] a){launch(a);}
}
