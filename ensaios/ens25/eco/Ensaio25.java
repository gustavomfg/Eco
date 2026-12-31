package eco;
import javafx.application.*;import javafx.stage.*;import javafx.scene.*;import javafx.animation.*;import javafx.util.Duration;import javafx.scene.control.*;import javafx.scene.input.*;import java.nio.file.*;import java.nio.file.attribute.*;import java.util.*;import java.util.stream.*;
/** Apagar quadros, com lixeira. */
public class Ensaio25 extends Main{Stage st;Path eco=Path.of(System.getProperty("user.home"),"Eco"),lix=eco.resolve(".lixeira");
 void ok(String t,boolean b){System.out.println((b?"ok   ":"FALHA ")+t);}
 Object c(String n){try{var f=Main.class.getDeclaredField(n);f.setAccessible(true);return f.get(this);}catch(Exception e){throw new RuntimeException(e);}}
 Quadro q(){return (Quadro)c("quadro");} Path raiz(){return ((Pasta)c("pasta")).raiz();} String aberto(){return raiz().getFileName().toString();}
 void t(KeyCode k,boolean ctrl){var alvo=st.getScene().getFocusOwner();for(var tp:List.of(KeyEvent.KEY_PRESSED,KeyEvent.KEY_RELEASED))javafx.event.Event.fireEvent(alvo,new KeyEvent(tp,"","",k,false,ctrl,false,false));}
 MenuButton menu(){return (MenuButton)c("menu");} MenuItem it(String n){return st.getScene().getRoot().lookupAll(".lateral .menu-button").stream().flatMap(m->((MenuButton)m).getItems().stream()).filter(i->n.equals(i.getText())).findFirst().get();}
 String lista(){return menu().getItems().stream().takeWhile(m->m instanceof RadioMenuItem).map(MenuItem::getText).collect(Collectors.joining(" "));}
 List<String> apag(){menu().getOnShowing().handle(null);return ((Menu)c("apagados")).getItems().stream().map(MenuItem::getText).toList();}
 String aviso(){var a=(Parent)c("aviso");return a.isVisible()?a.getChildrenUnmodifiable().stream().filter(x->x instanceof Label).map(x->((Label)x).getText()).collect(Collectors.joining()):"";}
 void desf(){((Button)c("desfazer")).fire();}
 String disco(Path p){try(var s=Files.walk(p)){return s.filter(Files::isRegularFile).sorted().map(x->{try{return p.relativize(x)+"="+Files.readString(x);}catch(Exception e){throw new RuntimeException(e);}}).collect(Collectors.joining("|"));}catch(Exception e){return "?";}}
 long naLixeira(){try(var s=Files.list(lix)){return s.count();}catch(Exception e){return 0;}}
 void modo(Path p,String m){try{Files.setPosixFilePermissions(p,PosixFilePermissions.fromString(m));}catch(Exception e){throw new RuntimeException(e);}}
 void foto(String n){try{var i=st.getScene().snapshot(null);int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(System.getProperty("fotos"),n));}catch(Exception e){throw new RuntimeException(e);}}
 String antes;
 public void start(Stage s)throws java.io.IOException{super.start(s);st=s;var p=new ArrayDeque<Runnable>();
  p.add(()->{ok("começa sem apagados",apag().isEmpty()&&((Menu)c("apagados")).isDisable());((Cartao)q().cartoes().getFirst()).texto.requestFocus();((Cartao)q().cartoes().getFirst()).texto.appendText(" mais");it("Apagar quadro…").fire();});
  p.add(()->{foto("apagar.png");ok("pergunta antes",c("pergunta")!=null&&Files.exists(eco.resolve("b")));t(KeyCode.ESCAPE,false);ok("Esc não apaga",c("pergunta")==null&&aberto().equals("b")&&naLixeira()==0);q().salvar();antes=disco(eco.resolve("b"));it("Apagar quadro…").fire();t(KeyCode.ENTER,false);});
  p.add(()->{ok("foi para a lixeira e abriu o vizinho: "+aviso(),aberto().equals("a")&&!Files.exists(eco.resolve("b"))&&naLixeira()==1&&aviso().equals("Quadro “b” apagado"));ok("lista sem ele: "+lista(),lista().equals("a c"));ok("inteiro, com .git, lixeira e o texto recém-escrito",disco(apagado()).equals(antes)&&antes.contains("mais")&&antes.contains(".git/config=x")&&antes.contains("lixeira/velho.md=y"));ok("aparece em apagados: "+apag(),apag().size()==1&&apag().getFirst().startsWith("b  ("));foto("apagar-aviso.png");desf();});
  p.add(()->{ok("Desfazer traz e abre: "+aviso(),aberto().equals("b")&&disco(eco.resolve("b")).equals(antes)&&naLixeira()==0&&lista().equals("a b c"));ok("com os cartões",q().cartoes().size()==1);apagarQuadro();});
  p.add(()->{ok("apagou de novo: "+aberto()+" | "+lista(),aberto().equals("a")&&lista().equals("a c"));t(KeyCode.DIGIT2,true);});
  p.add(()->{ok("Ctrl+2 segue a lista nova: "+aberto(),aberto().equals("c"));criar("b");apag();((Menu)c("apagados")).getItems().getFirst().fire();ok("nome já reusado: volta com número",aberto().equals("b 2")&&disco(raiz()).equals(antes)&&Files.exists(eco.resolve("b")));
    for(int i=0;i<3;i++){ok("apagou "+aberto(),apagarQuadro()==null);}ok("três na lixeira, um aberto: "+lista(),naLixeira()==3&&!lista().contains(" "));String ultimo=aberto();ok("o último também",apagarQuadro()==null);ok("abriu um novo e vazio: "+aberto(),aberto().equals("meu-quadro")&&q().vazio.get()&&!ultimo.equals("meu-quadro"));
    ok("apagar o meu-quadro abre outro igual",apagarQuadro()==null&&aberto().equals("meu-quadro")&&Files.isDirectory(raiz())&&naLixeira()==5);ok("apagados do mais novo ao mais antigo: "+apag(),apag().size()==5);
    try{Files.createDirectories(lix.resolve("coisa minha"));}catch(Exception e){}ok("pasta estranha na lixeira não aparece",apag().size()==5);
    modo(eco,"r-xr-xr-x");String r=apagarQuadro();ok("sem permissão, não apaga e diz: "+r,r!=null&&aberto().equals("meu-quadro")&&Files.exists(raiz()));modo(eco,"rwxr-xr-x");
    abrir(eco.resolveSibling("fora"));ok("de fora de ~/Eco: não deixa",it("Apagar quadro…").isDisable());});
  p.add(()->{apag();((Menu)c("apagados")).getItems().stream().filter(x->x.getText().startsWith("a ")).findFirst().get().fire();((Cartao)q().cartoes().getFirst()).texto.appendText(" recém");ok("apaga com texto por salvar",aberto().equals("a")&&apagarQuadro()==null);});
  p.add(()->{});p.add(()->{});
  p.add(()->{ok("o salvamento atrasado não recria a pasta, e o texto foi junto",!Files.exists(eco.resolve("a"))&&disco(lix).contains("texto a recém")&&!aberto().equals("a"));});
  p.add(()->{try{ok("a preferência aponta para um que existe",Files.isDirectory(Path.of(new Preferencias().ler("quadro",""))));}catch(Exception e){ok("pref",false);}ok("fim",true);Platform.exit();});
  var t=new Timeline(new KeyFrame(Duration.millis(400),e->{var r=p.poll();if(r!=null)try{r.run();}catch(Throwable x){x.printStackTrace();ok("exceção",false);Platform.exit();}}));t.setCycleCount(-1);t.play();}
 Path apagado(){try(var s=Files.list(lix)){return s.findFirst().get();}catch(Exception e){throw new RuntimeException(e);}}
 public static void main(String[] a){launch(a);}}
