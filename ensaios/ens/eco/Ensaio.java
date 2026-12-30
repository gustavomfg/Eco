package eco;
import java.nio.file.*; import java.util.*;
import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.scene.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio extends Application {
  Stage st; Quadro q; Path pasta; String fotos; List<Runnable> passos=new ArrayList<>();
  void ok(String n, boolean b){System.out.println((b?"ok   ":"FALHA ")+n);}
  // Alvo escolhido pelo pick real da cena
  void mouse(javafx.event.EventType<MouseEvent> t,double x,double y,int c,boolean still){
    Node alvo=pick(st.getScene().getRoot(),x,y);
    if(t==MouseEvent.MOUSE_PRESSED) preso=alvo; else alvo=preso;
    boolean down=t!=MouseEvent.MOUSE_RELEASED&&t!=MouseEvent.MOUSE_CLICKED;
    var p=alvo.sceneToLocal(x,y);
    Event.fireEvent(alvo,new MouseEvent(st.getScene(),alvo,t,x,y,x,y,MouseButton.PRIMARY,c,false,false,false,false,down,false,false,false,false,still,new PickResult(alvo,x,y)));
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
  long md(Path d){try(var s=Files.list(d)){return s.filter(p->p.toString().endsWith(".md")).count();}catch(Exception e){return 0;}}
  Cartao ult(){return (Cartao)q.cartoes().getLast();}
  public void start(Stage s)throws Exception{st=s;pasta=Path.of(getParameters().getRaw().get(0));fotos=getParameters().getRaw().get(1);
    q=new Quadro(new Pasta(pasta),t->ok("aviso inesperado: "+t,false),(a,b)->{});q.atalhos=new Atalhos(new Preferencias());
    // usa a janela real: Main lê os argumentos, então aqui repete a cena com o mesmo CSS
    var c=new Scene(new javafx.scene.layout.StackPane(q),1000,700);c.getStylesheets().add(Main.class.getResource("eco.css").toExternalForm());q.carregar();s.setScene(c);s.setTitle("Eco (ensaio)");s.show();System.out.println("cena "+c.getWidth()+"x"+c.getHeight());q.requestFocus();
    double[] g=new double[4];
    passos.add(()->{ok("carregou cartão antigo",q.cartoes().size()==1&&ult().texto.getText().startsWith("ola"));
      mouse(MouseEvent.MOUSE_PRESSED,650,250,2,true);mouse(MouseEvent.MOUSE_RELEASED,650,250,2,true);mouse(MouseEvent.MOUSE_CLICKED,650,250,2,true);});
    passos.add(()->{ok("dois cliques criam",q.cartoes().size()==2);ok("texto com foco",ult().texto.isFocused());ult().texto.setText("xFotossíntese\n\nluz + água + CO₂ → glicose + O₂");
      tecla(KeyCode.DIGIT0,false);tecla(KeyCode.DELETE,false);ok("0 e Delete no texto não mexem no quadro",q.cartoes().size()==2);});
    passos.add(()->{foto("1.png");try{ok("texto salvo sozinho",Files.readString(pasta.resolve("cartao-2.md")).startsWith("Fotoss"));}catch(Exception e){ok("salvo "+e,false);}
      Cartao k=ult();g[0]=k.getLayoutX();var b=k.localToScene(60,12);mouse(MouseEvent.MOUSE_PRESSED,b.getX(),b.getY(),1,true);mouse(MouseEvent.MOUSE_DRAGGED,b.getX()+80,b.getY()+60,1,false);mouse(MouseEvent.MOUSE_RELEASED,b.getX()+80,b.getY()+60,1,false);
      System.out.println("moveu "+(k.getLayoutX()-g[0])+","+(k.getLayoutY())+" b="+b+" cena="+st.getScene().getWidth()+"x"+st.getScene().getHeight()+" alvo="+pick(st.getScene().getRoot(),b.getX(),b.getY()));ok("arrastou pela barra",Math.abs(k.getLayoutX()-g[0]-80)<.01);ok("cartão selecionado",k.isFocused());
      mouse(MouseEvent.MOUSE_PRESSED,520,40,1,true);mouse(MouseEvent.MOUSE_DRAGGED,470,10,1,false);mouse(MouseEvent.MOUSE_RELEASED,470,10,1,false);
      var a=k.localToScene(0,0);ok("arrastou o quadro",Math.abs(a.getX()-(g[0]+30))<.01);
      Event.fireEvent(q,new ScrollEvent(ScrollEvent.SCROLL,a.getX(),a.getY(),a.getX(),a.getY(),false,false,false,false,false,false,0,-120,0,-120,ScrollEvent.HorizontalTextScrollUnits.NONE,0,ScrollEvent.VerticalTextScrollUnits.NONE,0,0,new PickResult(q,a.getX(),a.getY())));
      var d=k.localToScene(0,0);ok("zoom preso ao cursor",d.distance(a)<.01&&k.localToScene(100,0).distance(d)<99);});
    passos.add(()->{foto("2.png");q.requestFocus();tecla(KeyCode.DIGIT0,false);Cartao k=ult();ok("0 volta",Math.abs(k.localToScene(0,0).getX()-k.getLayoutX())<.01);
      g[0]=k.getLayoutX();k.requestFocus();foto("3.png");tecla(KeyCode.DELETE,false);
      ok("Delete apaga da tela e da pasta",q.cartoes().size()==1&&md(pasta)==1&&md(pasta.resolve("lixeira"))==1);
      tecla(KeyCode.Z,true);ok("Ctrl+Z traz de volta no lugar",q.cartoes().size()==2&&md(pasta)==2&&md(pasta.resolve("lixeira"))==0&&ult().getLayoutX()==g[0]&&ult().texto.getText().startsWith("Fotoss"));
      ((javafx.scene.control.Button)ult().lookup(".fechar")).fire();ok("× apaga",md(pasta)==1&&md(pasta.resolve("lixeira"))==1);tecla(KeyCode.Z,true);
      try{var p=new Pasta(pasta);ok("reabrir mantém posição",p.posicao("cartao-2.md")[0]==g[0]&&p.cartoes().size()==2);}catch(Exception e){ok("reabrir "+e,false);}
      Platform.exit();});
    var t=new Timeline();for(int i=0;i<passos.size();i++){var p=passos.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(2000*(i+1)),e->{try{p.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  public static void main(String[] a){launch(a);}
}
