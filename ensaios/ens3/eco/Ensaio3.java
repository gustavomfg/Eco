package eco;
import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio3 extends Main {
  Scene popup(int k){var l=Window.getWindows().stream().filter(w->w instanceof PopupWindow&&w.isShowing()).toList();return l.size()>k?l.get(k).getScene():null;}
  void foto(Scene c,String n){if(c==null)return;try{var i=c.snapshot(null);int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(System.getProperty("fotos")+"/",n));}catch(Exception e){e.printStackTrace();}}
  void cor(String q,int k){var c=popup(k);if(c==null){System.out.println(q+": sem popup");return;}var l=(Label)c.getRoot().lookup(".menu-item > .label");var m=(javafx.scene.layout.Region)c.getRoot().lookup(".context-menu");
    System.out.println(q+": texto="+l.getTextFill()+" fundo="+(m.getBackground()==null?"nenhum":m.getBackground().getFills().getLast().getFill()));}
  public void start(Stage s)throws java.io.IOException{super.start(s);List<Runnable> p=new ArrayList<>();
   java.util.function.Supplier<MenuButton> mb=()->((MenuButton)List.copyOf(s.getScene().getRoot().lookupAll(".lateral .menu-button")).getLast());
   for(boolean esc:new boolean[]{true,false,true}){
     p.add(()->mb.get().show());p.add(()->{cor("menu antes",0);var c=popup(0);for(var k:new javafx.scene.input.KeyCode[]{javafx.scene.input.KeyCode.DOWN,javafx.scene.input.KeyCode.RIGHT})javafx.event.Event.fireEvent(c.getFocusOwner()!=null?c.getFocusOwner():c.getRoot(),new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,"","",k,false,false,false,false));});
     p.add(()->{cor("submenu",1);foto(popup(0),"m"+esc+".png");foto(popup(1),"s"+esc+".png");var c=popup(1);for(var k:(esc?new javafx.scene.input.KeyCode[]{javafx.scene.input.KeyCode.DOWN,javafx.scene.input.KeyCode.ENTER}:new javafx.scene.input.KeyCode[]{javafx.scene.input.KeyCode.ENTER}))javafx.event.Event.fireEvent(c.getFocusOwner()!=null?c.getFocusOwner():c.getRoot(),new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,"","",k,false,false,false,false));
 var it=((Menu)mb.get().getItems().stream().filter(i->"Tema".equals(i.getText())).findFirst().get()).getItems();System.out.println("quis "+(esc?"escuro":"claro")+" -> marcados claro="+((RadioMenuItem)it.get(0)).isSelected()+" escuro="+((RadioMenuItem)it.get(1)).isSelected()+" pref="+new Preferencias().ler("tema","-"));mb.get().hide();System.out.println("@"+(esc?"escuro":"claro"));});}
   p.add(()->mb.get().show());p.add(()->{cor("menu final",0);Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(400*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  public static void main(String[] a){launch(a);}
}
