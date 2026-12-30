package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio6 extends Main {
  Stage st; Path d; String fotos;
  void ok(String n,boolean b){System.out.println((b?"ok   ":"FALHA ")+n);}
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

  void risco(double... p){mouse(MouseEvent.MOUSE_PRESSED,p[0],p[1],1,true);for(int i=2;i<p.length;i+=2)mouse(MouseEvent.MOUSE_DRAGGED,p[i],p[i+1],1,false);mouse(MouseEvent.MOUSE_RELEASED,p[p.length-2],p[p.length-1],1,false);}

  String svg(){try{return Files.readString(d.resolve("desenho.svg"));}catch(Exception e){return "";}}
  Forma u(){return (Forma)quadro.formas().getLast();} int n(){return quadro.formas().size();}
  TextArea campo(){return (TextArea)st.getScene().getFocusOwner();}
  double[] onda(double x,double y,int n){var r=new double[2*n];for(int i=0;i<n;i++){r[2*i]=x+i*6;r[2*i+1]=y+40*Math.sin(i/6.0);}return r;}

  Node barra(){return st.getScene().lookup(".barra-pincel");}
  ToggleButton bt(Object v){for(Node n:barra().lookupAll(".toggle-button"))if(n.getUserData().equals(v))return (ToggleButton)n;return null;}
  // clique de verdade no botão, com pressionar e soltar no ponto da tela
  void botao(Object v){var b=bt(v);var c=b.localToScene(b.getWidth()/2,4);mouse(MouseEvent.MOUSE_ENTERED,c.getX(),c.getY(),0,true,b);mouse(MouseEvent.MOUSE_PRESSED,c.getX(),c.getY(),1,true,b);mouse(MouseEvent.MOUSE_RELEASED,c.getX(),c.getY(),1,true,b);}
  void mouse(javafx.event.EventType<MouseEvent> t,double x,double y,int c,boolean still,Node alvo){boolean down=t==MouseEvent.MOUSE_PRESSED;var p=alvo.sceneToLocal(x,y);Event.fireEvent(alvo,new MouseEvent(st.getScene(),alvo,t,p.getX(),p.getY(),x,y,MouseButton.PRIMARY,c,false,false,false,false,down,false,false,false,false,still,new PickResult(alvo,x,y)));}
  String todas(){return quadro.formas().stream().map(f->((Forma)f).svg()).reduce("",String::concat);}
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;d=Path.of(getParameters().getRaw().get(0));fotos=getParameters().getRaw().get(1);List<Runnable> p=new ArrayList<>();
   p.add(()->{long ant=Long.getLong("antigas",-1);ok("desenho antigo abre inteiro ("+n()+")",n()==ant);ok("tudo na espessura de antes",quadro.formas().stream().allMatch(f->((Forma)f).pincel.get().equals(Pincel.PADRAO)));
     ok("barra escondida na seleção",!barra().isVisible());while(n()>0){u().requestFocus();tecla(KeyCode.DELETE,false);}
     tecla(KeyCode.P,false);});
   p.add(()->{ok("lápis mostra a barra com pontas",barra().isVisible()&&bt(Pincel.Ponta.REDONDA).isVisible()&&bt(2.5).isSelected());double y=120;
     for(var po:Pincel.Ponta.values()){botao(po);double x=600;for(double g:new double[]{1.5,2.5,5,10}){botao(g);risco(onda(x,y+50,22));x+=145;}y+=110;}
     ok("12 traços com cada combinação",n()==12&&((Forma)quadro.formas().get(6)).pincel.get().equals(new Pincel(5,Pincel.Ponta.CALIGRAFICA)));
     risco(320,186,360,186,420,186,500,187);ok("marca-texto por cima do cartão",u().pincel.get().ponta()==Pincel.Ponta.MARCA_TEXTO);
     botao(2.5);botao(Pincel.Ponta.CALIGRAFICA);var v=new double[120];for(int i=0;i<60;i++){v[2*i]=200+90*Math.cos(i/9.5);v[2*i+1]=420+70*Math.sin(i/9.5);}risco(v);risco(400,420);
     tecla(KeyCode.R,false);botao(10.0);});
   p.add(()->{ok("retângulo: barra sem pontas",barra().isVisible()&&!bt(Pincel.Ponta.REDONDA).isVisible());risco(120,560,300,680);ok("retângulo grosso, selecionado e com a barra",u().pincel.get().grossura()==10&&u().isFocused()&&barra().isVisible());
     var r=u();botao(1.5);ok("mudar o selecionado, sem perder a seleção",r.pincel.get().grossura()==1.5&&r.isFocused());tecla(KeyCode.Z,true);ok("Ctrl+Z volta a espessura, e a barra acompanha",r.pincel.get().grossura()==10&&bt(10.0).isSelected());
     int k=0;for(double g:new double[]{1.5,2.5,5,10}){tecla(KeyCode.A,false);botao(g);risco(340+k*70,680,390+k*70,560);k++;}
     ok("setas",n()==20);quadro.requestFocus();ok("sem seleção a barra some",!barra().isVisible());});
   p.add(()->{foto("pincel.png");var t=(Forma)quadro.formas().get(1);t.requestFocus();ok("traço selecionado mostra pontas",bt(Pincel.Ponta.REDONDA).isVisible());botao(Pincel.Ponta.CALIGRAFICA);ok("trocar a ponta de um traço pronto",t.pincel.get().ponta()==Pincel.Ponta.CALIGRAFICA);botao(Pincel.Ponta.MARCA_TEXTO);botao(Pincel.Ponta.REDONDA);});
   p.add(()->{foto("pincel2.png");String a=todas();abrir(d);{String b=todas();var ma=java.util.regex.Pattern.compile("-?[0-9]+\\.[0-9]+").matcher(a);var mb=java.util.regex.Pattern.compile("-?[0-9]+\\.[0-9]+").matcher(b);double maior=0;int q=0;while(ma.find()&&mb.find()){q++;maior=Math.max(maior,Math.abs(Double.parseDouble(ma.group())-Double.parseDouble(mb.group())));}
     String z="-?[0-9]+\\.[0-9]+";System.out.println("reabrir: "+q+" números, maior diferença "+maior+", formas "+n());ok("reabrir traz tudo igual",a.replaceAll(z,"#").equals(b.replaceAll(z,"#"))&&maior<=0.11&&n()==20);}var pr=new Preferencias();ok("lembra espessura e ponta",pr.ler("espessura","").equals("2.5")&&pr.ler("ponta","").equals("REDONDA"));
     setEscuro(true);exportar(new java.io.File(fotos,"pincel-export.png"));setEscuro(false);try{Files.copy(d.resolve("desenho.svg"),Path.of(fotos,"pincel.svg"),StandardCopyOption.REPLACE_EXISTING);System.out.println("svg "+Files.size(d.resolve("desenho.svg"))+" bytes");}catch(Exception e){ok(""+e,false);}Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(1100*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  public static void main(String[] a){launch(a);}
}
