package eco;
import java.nio.file.*; import java.util.*; import javafx.animation.*; import javafx.application.*; import javafx.event.Event; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.stage.*; import javafx.util.Duration;
public class Ensaio12 extends Main {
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
  MenuButton aj(){return (MenuButton)List.copyOf(st.getScene().getRoot().lookupAll(".lateral .menu-button")).getLast();}
  List<String> lista(){var r=new ArrayList<String>();for(var i:mb().getItems()){if(!(i instanceof RadioMenuItem q))break;r.add((q.isSelected()?"*":"")+q.getText());}return r;}
  Node painel(){return st.getScene().lookup(".veu .painel");} TextField cp(){return (TextField)st.getScene().getFocusOwner();}
  String erro(){var l=(Label)st.getScene().lookup(".erro");return l.isVisible()?l.getText():null;}
  String pref(){try{return Files.readString(Path.of(System.getenv("XDG_CONFIG_HOME"),"eco/eco.properties"));}catch(Exception e){return "";}}
  Path posse(){return eco;}
  public void start(Stage s)throws java.io.IOException{super.start(s);st=s;fotos=System.getProperty("fotos");List<Runnable> p=new ArrayList<>();
   p.add(()->{ok("abre meu-quadro e lista em ordem",lista().equals(List.of("Álgebra","Biologia","*meu-quadro")));System.out.println("   "+lista());ok("título",st.getTitle().equals("Eco — meu-quadro"));ok("pasta oculta fora da lista",it(".oculta")==null);
     var q0=quadro;tecla(KeyCode.R,false);risco(650,450,850,550);it("Biologia").fire();ok("um clique troca",st.getTitle().equals("Eco — Biologia")&&lista().contains("*Biologia")&&!lista().contains("*meu-quadro")&&n()==0&&quadro!=q0);ok("o anterior foi salvo",existe("meu-quadro/desenho.svg"));ok("lembra o último",pref().contains("Biologia"));
     var q1=quadro;it("Biologia").fire();ok("clicar no aberto não recarrega",quadro==q1);it("meu-quadro").fire();ok("voltar traz o desenho",n()==1);});
   p.add(()->{it("Novo quadro…").fire();ok("pergunta o nome",painel()!=null&&cp().getText().isEmpty());tecla(KeyCode.ENTER,false);ok("vazio não vale","Escreva um nome".equals(erro()));for(String r:new String[]{"Biologia","a/b","../x",".x","x".repeat(300)}){cp().setText(r);ok("digitar limpa o erro",erro()==null);tecla(KeyCode.ENTER,false);ok("recusa "+(r.length()>20?"nome longo":r)+": "+erro(),erro()!=null&&painel()!=null);}
     cp().setText("Biologia");tecla(KeyCode.ENTER,false);});
   p.add(()->{foto("novo-erro.png");tecla(KeyCode.TAB,false);ok("Tab não sai do campo",st.getScene().getFocusOwner() instanceof TextField);tecla(KeyCode.ESCAPE,false);ok("Esc fecha e volta ao quadro",painel()==null&&quadro.isFocused()&&st.getTitle().endsWith("meu-quadro"));
     it("Novo quadro…").fire();cp().setText("  Física_2 ");tecla(KeyCode.ENTER,false);ok("cria, abre e marca",painel()==null&&existe("Física_2")&&st.getTitle().equals("Eco — Física_2")&&lista().contains("*Física_2")&&n()==0);ok("_ não vira atalho",!it("Física_2").isMnemonicParsing());
     });
   p.add(()->{tecla(KeyCode.R,false);risco(300,300,500,400);var r=u();var q=quadro;mouse(MouseEvent.MOUSE_PRESSED,700,500,2,true);mouse(MouseEvent.MOUSE_RELEASED,700,500,2,true);mouse(MouseEvent.MOUSE_CLICKED,700,500,2,true);ok("cartão no quadro novo",quadro.cartoes().size()==1);var c=(Cartao)quadro.cartoes().getFirst();c.texto.setText("F = m a");c.requestFocus();tecla(KeyCode.DELETE,false);ok("cartão apagado",quadro.cartoes().isEmpty());
     it("Renomear quadro…").fire();ok("já vem com o nome",cp().getText().equals("Física_2")&&cp().getSelectedText().equals("Física_2"));tecla(KeyCode.ENTER,false);ok("mesmo nome só fecha",painel()==null&&existe("Física_2"));
     it("Renomear quadro…").fire();cp().setText("Álgebra");tecla(KeyCode.ENTER,false);ok("não passa por cima de outro",erro()!=null&&existe("Física_2")&&existe("Álgebra/cartao-1.md"));cp().setText("Mecânica");tecla(KeyCode.ENTER,false);
     ok("renomeia a pasta",existe("Mecânica")&&!existe("Física_2")&&st.getTitle().equals("Eco — Mecânica")&&lista().contains("*Mecânica")&&!lista().contains("Física_2"));ok("o quadro continua o mesmo",quadro==q&&u()==r);ok("lembra o nome novo",pref().contains("Mec"));
     tecla(KeyCode.Z,true);ok("Ctrl+Z traz o cartão depois de renomear",quadro.cartoes().size()==1&&existe("Mecânica/cartao-1.md"));c.texto.setText("F = m·a");quadro.salvar();try{ok("e salva na pasta nova",Files.readString(eco.resolve("Mecânica/cartao-1.md")).equals("F = m·a")&&!existe("Física_2"));}catch(Exception e){ok(""+e,false);}
     quadro.requestFocus();aj().show();});
   for(int k=0;k<3;k++){int z=k;p.add(()->{if(!aj().isShowing())aj().show();});p.add(()->{var c=Window.getWindows().stream().filter(v->v instanceof ContextMenu).findFirst().get().getScene();for(var t:new KeyCode[]{KeyCode.DOWN,KeyCode.RIGHT})Event.fireEvent(c.getFocusOwner()!=null?c.getFocusOwner():c.getRoot(),new KeyEvent(KeyEvent.KEY_PRESSED,"","",t,false,false,false,false));});
    p.add(()->{ok("teclado chega ao Tema, vez "+z,((Menu)it("Tema")).isShowing());aj().hide();try{if(z==1)Files.createDirectory(eco.resolve("Zoologia"));if(z==2)Files.delete(eco.resolve("Zoologia"));}catch(Exception e){ok(""+e,false);}(z==2?mb():aj()).show();});}
   p.add(()->{ok("menu abre com a lista",mb().isShowing());try{var w=Window.getWindows().stream().filter(v->v instanceof javafx.scene.control.ContextMenu).findFirst().get();st2=w.getScene();salva(st2.snapshot(null),"menu-quadros.png");Files.createDirectory(eco.resolve("Por fora"));}catch(Exception e){ok(""+e,false);}mb().hide();mb().show();ok("pasta criada por fora aparece",lista().contains("Por fora"));mb().hide();
     abrir(eco.resolveSibling("solta"));ok("de fora de ~/Eco: aparece marcada",lista().getFirst().equals("*solta")&&lista().size()==6);ok("e não deixa renomear",it("Renomear quadro…").isDisable());it("Biologia").fire();ok("ao sair, some da lista",!lista().contains("solta")&&!it("Renomear quadro…").isDisable());
     setEscuro(true);it("Renomear quadro…").fire();});
   p.add(()->{foto("renomear-escuro.png");var v=st.getScene().lookup(".veu");mouse(MouseEvent.MOUSE_PRESSED,100,600,1,true);ok("clicar fora fecha",painel()==null);Platform.exit();});
   var t=new Timeline();for(int i=0;i<p.size();i++){var r=p.get(i);t.getKeyFrames().add(new KeyFrame(Duration.millis(600*(i+1)),e->{try{r.run();}catch(Throwable x){x.printStackTrace();Platform.exit();}}));}t.play();}
  Scene st2; boolean existe(String n){return Files.exists(eco.resolve(n));}
  void salva(javafx.scene.image.WritableImage i,String n)throws Exception{int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(fotos,n));}
  public static void main(String[] a){launch(a);}
}
