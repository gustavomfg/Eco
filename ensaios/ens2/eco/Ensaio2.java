package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio2 extends Main {
  Stage st; static Path d;
  void ok(String n,boolean b){System.out.println((b?"ok   ":"FALHA ")+n);}
  void foto(Scene c,String n){try{var i=c.snapshot(null);int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",d.resolve(n).toFile());}catch(Exception e){e.printStackTrace();}}
  String aviso(){return ((Label)st.getScene().lookup(".aviso .label")).getText();}
  boolean avisoVis(){return st.getScene().lookup(".aviso").isVisible();}
  Scene popup(int k){var l=Window.getWindows().stream().filter(w->w instanceof PopupWindow).toList();return l.size()>k?l.get(k).getScene():null;}
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;List<Runnable> p=new ArrayList<>();
   p.add(()->{ok("abre o último quadro",quadro.cartoes().size()==2&&s.getTitle().equals("Eco — A"));
     var c=(Cartao)quadro.cartoes().getFirst();c.texto.requestFocus();c.texto.appendText("!");
     Event.fireEvent(c.texto,new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.S,false,true,false,false));
     try{ok("Ctrl+S dentro do texto salva",Files.readString(d.resolve("A/cartao-1.md")).endsWith("!")&&aviso().equals("Salvo"));}catch(Exception e){ok("ler "+e,false);}
     foto(s.getScene(),"claro.png");System.out.println("@show1");((MenuButton)s.getScene().lookup(".lateral .menu-button")).show();});
   p.add(()->{System.out.println("@foto1");foto(popup(0),"menu-claro.png");System.out.println("@hide");((MenuButton)s.getScene().lookup(".lateral .menu-button")).hide();
     var mb=((MenuButton)List.copyOf(s.getScene().getRoot().lookupAll(".lateral .menu-button")).getLast());System.out.println("@tema");((RadioMenuItem)((Menu)mb.getItems().stream().filter(i->"Tema".equals(i.getText())).findFirst().get()).getItems().get(1)).fire();((RadioMenuItem)((Menu)mb.getItems().stream().filter(i->"Fundo".equals(i.getText())).findFirst().get()).getItems().get(2)).fire();System.out.println("@show2");mb.show();((Menu)mb.getItems().stream().filter(i->"Fundo".equals(i.getText())).findFirst().get()).show();});
   p.add(()->{foto(popup(0),"menu-escuro.png");if(popup(1)!=null)foto(popup(1),"sub.png");((MenuButton)List.copyOf(s.getScene().getRoot().lookupAll(".lateral .menu-button")).getLast()).hide();foto(s.getScene(),"escuro.png");
     exportar(d.resolve("quadro.png").toFile());ok("exportou, "+aviso(),Files.exists(d.resolve("quadro.png")));
     exportar(d.resolve("nao/existe.png").toFile());ok("falha ao exportar avisa: "+aviso(),aviso().startsWith("Não consegui"));
     abrir(d.resolve("A/cartao-1.md"));ok("pasta inválida mantém o quadro: "+aviso(),quadro.cartoes().size()==2&&aviso().startsWith("Não"));
     abrir(d.resolve("B"));ok("abre outro quadro, avisa do ilegível: "+aviso(),quadro.cartoes().size()==1&&avisoVis()&&aviso().contains("ruim.md")&&s.getTitle().endsWith("B"));});
   p.add(()->{foto(s.getScene(),"B.png");var pr=new Preferencias();ok("lembra quadro, tema e fundo",pr.ler("quadro","").endsWith("/B")&&pr.ler("tema","").equals("escuro")&&pr.ler("fundo","").equals("GRADE"));Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(1200*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  public static void main(String[] a){d=Path.of(System.getProperty("d"));launch();}
}
