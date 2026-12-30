package eco;
import javafx.application.*; import javafx.stage.*; import javafx.animation.*; import javafx.util.Duration; import java.nio.file.*;import javafx.scene.*;import javafx.scene.image.*;import java.util.*;import java.net.URI;
public class Ensaio20 extends Main{Stage st;static final String LINK="https://discord.com/api/webhooks/123456789012345678/"+"x".repeat(68);
 Discord discord(){return new Discord(URI.create("http://127.0.0.1:9/"),java.time.Duration.ofSeconds(3));}
 void ok(String t,boolean b){System.out.println((b?"ok   ":"FALHA ")+t);}
 void foto(String n){try{var i=st.getScene().snapshot(null);int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(System.getProperty("fotos"),n));}catch(Exception e){throw new RuntimeException(e);}}
 Quadro q(){return (Quadro)st.getScene().lookup(".quadro");}
 Object campo(Class<?> c,Object o,String n)throws Exception{var f=c.getDeclaredField(n);f.setAccessible(true);return f.get(o);}
 public void start(Stage s)throws java.io.IOException{super.start(s);st=s;
  var p1=new PauseTransition(Duration.millis(900));p1.setOnFinished(e->{try{Quadro q=(Quadro)campo(Main.class,this,"quadro");
    Cartao c=(Cartao)q.cartoes().stream().filter(n->((Cartao)n).nome.equals("cartao-1.md")).findFirst().get();
    c.texto.requestFocus();c.texto.selectRange(3,8);ok("em edição",c.texto.getOpacity()==1);
    var m=Main.class.getDeclaredMethod("compartilhar");m.setAccessible(true);m.invoke(this);}catch(Exception x){throw new RuntimeException(x);}});p1.play();
  var p2=new PauseTransition(Duration.millis(3500));p2.setOnFinished(e->{try{var pn=(PainelDiscord)campo(Main.class,this,"previa");ok("prévia abriu",pn!=null);
    var pac=(PainelDiscord.Pacote)campo(PainelDiscord.class,pn,"pacote");ok("1 item",pac.itens()==1);ok("texto vai cru",pac.textos().contains("# Fotossíntese")&&pac.textos().contains("**água e CO₂**")&&!pac.textos().contains("longo"));
    Files.write(Path.of(System.getProperty("fotos"),"junto-png.png"),pac.png());foto("junto-previa.png");semGrifo(false);setEscuro(true);}catch(Exception x){x.printStackTrace();ok("sem erro",false);}});p2.play();
  var p3=new PauseTransition(Duration.millis(5500));p3.setOnFinished(e->{try{semGrifo(true);}catch(Exception x){x.printStackTrace();ok("sem erro",false);}ok("fim",true);Platform.exit();});p3.play();}
 int dif(WritableImage a,WritableImage b){int n=0;for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++)if(a.getPixelReader().getArgb(x,y)!=b.getPixelReader().getArgb(x,y))n++;return n;}
 Cartao ct(Quadro q,int i){return (Cartao)q.cartoes().stream().filter(n->((Cartao)n).nome.equals("cartao-"+i+".md")).findFirst().get();}
 void semGrifo(boolean esc)throws Exception{var q=(Quadro)campo(Main.class,this,"quadro");{{var p0=q.imagem(List.of());var p1=q.imagem(List.of());int d=dif(p0,p1);grava(p0,"troca-0-"+esc);grava(p1,"troca-1-"+esc);ok("sem grifo nenhum, 1ª e 2ª foto após trocar o tema iguais ("+d+")",d==0);}for(int i=1;i<=2;i++){var c=ct(q,i);String t=(esc?"escuro":"claro")+", cartão "+i;
   c.texto.deselect();var limpa=q.imagem(List.of());var telaLimpa=st.getScene().snapshot(null);var soLimpa=q.imagem(List.of(c));c.texto.selectRange(3,8);var g=q.imagem(List.of());var so=q.imagem(List.of(c));
   ok(t+": imagem inteira sem grifo ("+dif(limpa,g)+")",dif(limpa,g)==0);ok(t+": imagem da seleção sem grifo",dif(soLimpa,so)==0);
   var tela=st.getScene().snapshot(null);ok(t+": na tela o grifo continua ("+dif(telaLimpa,tela)+")",c.texto.getSelection().getLength()==5&&(previaFora()||dif(telaLimpa,tela)>0));
   if(i==2)try{var b=png(q,g);Files.write(Path.of(System.getProperty("fotos"),"sem-grifo-"+(esc?"escuro":"claro")+".png"),b);}catch(Exception x){throw x;}c.texto.deselect();}}}
 void grava(WritableImage i,String n)throws Exception{int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(System.getProperty("fotos"),n+".png"));}
 boolean previaFora(){return false;}
 byte[] png(Quadro q,WritableImage i)throws Exception{var m=Main.class.getDeclaredMethod("png",List.class);m.setAccessible(true);return (byte[])m.invoke(this,List.of());}
 public static void main(String[] a){launch(a);}}
