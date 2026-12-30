package eco;
import javafx.application.*;import javafx.stage.*;import javafx.animation.*;import javafx.util.Duration;import javafx.scene.control.*;import javafx.scene.input.*;import java.nio.file.*;import java.util.*;import java.util.stream.*;
public class Ensaio22 extends Main{Stage st;Path eco=Path.of(System.getProperty("user.home"),"Eco");
 void ok(String t,boolean b){System.out.println((b?"ok   ":"FALHA ")+t);}
 Object c(String n){try{var f=Main.class.getDeclaredField(n);f.setAccessible(true);return f.get(this);}catch(Exception e){throw new RuntimeException(e);}}
 Quadro q(){return (Quadro)c("quadro");} String aberto(){return ((Pasta)c("pasta")).raiz().getFileName().toString();} MenuButton menu(){return (MenuButton)c("menu");}
 void tecla(KeyCode k,String t){var alvo=st.getScene().getFocusOwner();for(var tp:List.of(KeyEvent.KEY_PRESSED,KeyEvent.KEY_RELEASED))javafx.event.Event.fireEvent(alvo,new KeyEvent(tp,t,t,k,false,true,false,false));}
 void n(int i){tecla(KeyCode.valueOf("DIGIT"+i),""+i);}
 String marcados(){return menu().getItems().stream().filter(m->m instanceof RadioMenuItem r&&r.isSelected()).map(MenuItem::getText).collect(Collectors.joining(","));}
 String lista(){return menu().getItems().stream().takeWhile(m->m instanceof RadioMenuItem).map(m->m.getText()+"="+(m.getAccelerator()==null?"-":m.getAccelerator().getName().replaceAll(".*\\+",""))).collect(Collectors.joining(" "));}
 String aviso(){var a=(javafx.scene.Parent)c("aviso");return a.isVisible()?a.getChildrenUnmodifiable().stream().filter(x->x instanceof Label).map(x->((Label)x).getText()).collect(Collectors.joining()):"";}
 Cartao ct(){return (Cartao)q().cartoes().getFirst();}
 void foto(String n){try{var i=st.getScene().snapshot(null);int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(System.getProperty("fotos"),n));}catch(Exception e){throw new RuntimeException(e);}}
 public void start(Stage s)throws java.io.IOException{super.start(s);st=s;var p=new ArrayDeque<Runnable>();
  p.add(()->{ok("dez quadros, nove números: "+lista(),lista().equals("a=1 b=2 c=3 d=4 e=5 f=6 g=7 h=8 i=9 j=-"));ok("abriu a",aberto().equals("a"));n(2);});
  p.add(()->{ok("Ctrl+2 abre b",aberto().equals("b")&&marcados().startsWith("b"));ok("aviso com o nome: "+aviso(),aviso().equals("b"));ok("título",st.getTitle().equals("Eco — b"));foto("troca.png");n(2);});
  p.add(()->{ok("Ctrl+2 de novo: continua em b e marcado: "+marcados(),aberto().equals("b")&&marcados().startsWith("b"));n(9);});
  p.add(()->{ok("Ctrl+9 abre i",aberto().equals("i"));n(1);});
  p.add(()->{ok("Ctrl+1 volta a a",aberto().equals("a"));ct().texto.requestFocus();ct().texto.appendText(" escrito agora");n(3);});
  p.add(()->{ok("escrevendo, Ctrl+3 troca",aberto().equals("c"));try{ok("salvou antes de trocar, sem o 3: "+Files.readString(eco.resolve("a/cartao-1.md")),Files.readString(eco.resolve("a/cartao-1.md")).equals("texto a escrito agora"));}catch(Exception e){ok("leu",false);}n(1);});
  p.add(()->{ok("voltou com o texto",ct().texto.getText().equals("texto a escrito agora"));try{Files.delete(eco.resolve("d/cartao-1.md"));Files.delete(eco.resolve("d"));}catch(Exception e){throw new RuntimeException(e);}n(4);});
  p.add(()->{ok("d sumiu por fora: "+aviso(),aberto().equals("a")&&aviso().contains("não está mais")&&!Files.exists(eco.resolve("d")));ok("lista e números refeitos: "+lista(),lista().equals("a=1 b=2 c=3 e=4 f=5 g=6 h=7 i=8 j=9")&&marcados().startsWith("a"));n(9);});
  p.add(()->{ok("Ctrl+9 agora abre j",aberto().equals("j"));renomear("0 novo nome");ok("renomear muda a ordem: "+lista(),lista().startsWith("0 novo nome=1 a=2"));n(2);});
  p.add(()->{ok("Ctrl+2 segue a lista nova",aberto().equals("a"));abrir(eco.getParent().resolve("fora"));ok("de fora, sem número: "+lista(),lista().startsWith("fora=- 0 novo nome=1 a=2"));n(1);});
  p.add(()->{ok("Ctrl+1 sai do de fora",aberto().equals("0 novo nome")&&!lista().contains("fora"));tecla(KeyCode.N,"n");});
  p.add(()->{ok("pergunta aberta",c("pergunta")!=null);n(2);ok("com pergunta aberta não troca",aberto().equals("0 novo nome"));tecla(KeyCode.ESCAPE,"");javafx.event.Event.fireEvent(st.getScene().getFocusOwner(),new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.ESCAPE,false,false,false,false));});
  p.add(()->{try{Files.setPosixFilePermissions(eco.resolve("0 novo nome"),java.nio.file.attribute.PosixFilePermissions.fromString("r-xr-xr-x"));}catch(Exception e){throw new RuntimeException(e);}ct().texto.requestFocus();ct().texto.appendText(" x");n(2);
    ok("não deu para salvar: fica e avisa: "+aviso()+" / "+marcados(),aberto().equals("0 novo nome")&&!aviso().isEmpty()&&marcados().startsWith("0 novo nome"));try{Files.setPosixFilePermissions(eco.resolve("0 novo nome"),java.nio.file.attribute.PosixFilePermissions.fromString("rwxr-xr-x"));}catch(Exception e){throw new RuntimeException(e);}menu().show();});
  p.add(()->{var w=Window.getWindows().stream().filter(x->x instanceof javafx.scene.control.ContextMenu).findFirst();w.ifPresent(x->{try{var i=x.getScene().snapshot(null);int a=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(a,h,1);for(int y=0;y<h;y++)for(int z=0;z<a;z++)b.setRGB(z,y,i.getPixelReader().getArgb(z,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(System.getProperty("fotos"),"troca-menu.png"));}catch(Exception e){throw new RuntimeException(e);}});ok("menu na foto",w.isPresent());ok("fim",true);Platform.exit();});
  var t=new Timeline(new KeyFrame(Duration.millis(400),e->{var r=p.poll();if(r!=null)try{r.run();}catch(Throwable x){x.printStackTrace();ok("exceção",false);Platform.exit();}}));t.setCycleCount(-1);t.play();}
 public static void main(String[] a){launch(a);}}
