package eco;
import javafx.application.*;import javafx.stage.*;import javafx.scene.*;import javafx.animation.*;import javafx.util.Duration;import javafx.scene.control.*;import javafx.scene.input.*;import java.nio.file.*;import java.util.*;import java.util.stream.*;
/** Atalhos editáveis. */
public class Ensaio24 extends Main{Stage st;
 void ok(String t,boolean b){System.out.println((b?"ok   ":"FALHA ")+t);}
 Object c(String n){try{var f=Main.class.getDeclaredField(n);f.setAccessible(true);return f.get(this);}catch(Exception e){throw new RuntimeException(e);}}
 Quadro q(){return (Quadro)c("quadro");} String aberto(){return ((Pasta)c("pasta")).raiz().getFileName().toString();}
 Atalhos at(){return (Atalhos)c("atalhos");}
 void t(KeyCode k,boolean ctrl,boolean shift,boolean alt){var alvo=st.getScene().getFocusOwner();for(var tp:List.of(KeyEvent.KEY_PRESSED,KeyEvent.KEY_RELEASED))javafx.event.Event.fireEvent(alvo,new KeyEvent(tp,"","",k,shift,ctrl,alt,false));}
 void t(KeyCode k){t(k,false,false,false);} void ct(KeyCode k){t(k,true,false,false);}
 PainelAtalhos pn(){return (PainelAtalhos)st.getScene().getRoot().getChildrenUnmodifiable().stream().filter(x->x instanceof PainelAtalhos).findFirst().orElse(null);}
 @SuppressWarnings("unchecked") Button b(Atalhos.Acao a){try{var f=PainelAtalhos.class.getDeclaredField("botoes");f.setAccessible(true);return ((Map<Atalhos.Acao,Button>)f.get(pn())).get(a);}catch(Exception e){throw new RuntimeException(e);}}
 String rec(){try{var f=PainelAtalhos.class.getDeclaredField("recado");f.setAccessible(true);return ((Label)f.get(pn())).getText();}catch(Exception e){throw new RuntimeException(e);}}
 MenuItem it(String n){return st.getScene().getRoot().lookupAll(".lateral .menu-button").stream().flatMap(m->((MenuButton)m).getItems().stream()).filter(i->n.equals(i.getText())).findFirst().get();}
 String ac(String n){var a=it(n).getAccelerator();return a==null?"-":a.getName();}
 String dica(Ferramenta f){return ((ToggleGroup)c("ferramentas")).getToggles().stream().filter(x->x.getUserData()==f).map(x->((ToggleButton)x).getTooltip().getText()).findFirst().get();}
 String arq(){try{var p=Path.of(System.getenv("XDG_CONFIG_HOME"),"eco/eco.properties");return Files.exists(p)?Files.readString(p):"";}catch(Exception e){throw new RuntimeException(e);}}
 void poe(String s){try{var p=Path.of(System.getenv("XDG_CONFIG_HOME"),"eco/eco.properties");Files.writeString(p,s);}catch(Exception e){throw new RuntimeException(e);}}
 void foto(String n){try{var i=st.getScene().snapshot(null);int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(System.getProperty("fotos"),n));}catch(Exception e){throw new RuntimeException(e);}}
 String pergunta(){return c("pergunta")==null?"não":"sim";}
 public void start(Stage s)throws java.io.IOException{super.start(s);st=s;var p=new ArrayDeque<Runnable>();var N=Atalhos.Acao.NOVO;var L=Atalhos.Acao.LAPIS;
  p.add(()->{ok("padrões no menu",ac("Novo quadro…").equals("Shortcut+N")&&ac("Renomear quadro…").equals("F2")&&ac("Exportar README").equals("Shift+Shortcut+R")|ac("Exportar README").equals("Shortcut+Shift+R")&&ac("Enviar para o GitHub…").equals("-"));System.out.println("   "+ac("Exportar README")+" | "+at().escrito(Atalhos.Acao.LEIAME));
    ok("dica do lápis: "+dica(Ferramenta.LAPIS),dica(Ferramenta.LAPIS).equals("Lápis (P)"));t(KeyCode.P);ok("P é o lápis",q().ferramenta.get()==Ferramenta.LAPIS);t(KeyCode.V,false,true,false);ok("Shift+V ainda vale",q().ferramenta.get()==Ferramenta.SELECIONAR);it("Atalhos…").fire();});
  p.add(()->{ok("painel abriu",pn()!=null);foto("atalhos.png");ct(KeyCode.N);t(KeyCode.P);ok("nada age por trás",pergunta().equals("não")&&q().ferramenta.get()==Ferramenta.SELECIONAR);
    b(N).fire();ok("esperando: "+b(N).getText(),b(N).getText().startsWith("Aperte"));foto("atalhos-esperando.png");
    t(KeyCode.CONTROL,true,false,false);ok("só o Ctrl continua esperando",b(N).getText().startsWith("Aperte"));
    Object[][] nao={{KeyCode.G,false,false,"sem Ctrl"},{KeyCode.O,true,false,"em uso"},{KeyCode.C,true,false,"copiar"},{KeyCode.Z,true,true,"refazer"},{KeyCode.DIGIT3,true,false,"quadros"},{KeyCode.DIGIT3,true,true,"mandar"},{KeyCode.ENTER,true,false,"Enter"},{KeyCode.NUMPAD4,true,false,"teclado numérico"},{KeyCode.UNDEFINED,true,false,"desconhecida"}};
    for(var x:nao){t((KeyCode)x[0],(boolean)x[1],(boolean)x[2],false);ok("recusa "+x[3]+": "+rec(),at().escrito(N).equals("Ctrl+N")&&b(N).getText().startsWith("Aperte")&&rec().contains("Tente outra"));}
    foto("atalhos-erro.png");ct(KeyCode.G);ok("trocou: "+rec(),b(N).getText().equals("Ctrl+G")&&ac("Novo quadro…").equals("Shortcut+G")&&arq().contains("atalho.novo=Shortcut+G"));
    b(L).fire();t(KeyCode.L,true,false,false);ok("ferramenta recusa Ctrl: "+rec(),at().escrito(L).equals("P"));t(KeyCode.V);ok("e a letra de outra",at().escrito(L).equals("P")&&rec().contains("Selecionar"));t(KeyCode.L);ok("lápis agora é L",b(L).getText().equals("L")&&dica(Ferramenta.LAPIS).equals("Lápis (L)"));
    b(Atalhos.Acao.DISCORD).fire();t(KeyCode.D,true,true,false);ok("dá atalho a quem não tinha: "+ac("Compartilhar no Discord…"),b(Atalhos.Acao.DISCORD).getText().equals("Ctrl+Shift+D"));
    b(Atalhos.Acao.RENOMEAR).fire();t(KeyCode.BACK_SPACE);ok("Backspace deixa sem",ac("Renomear quadro…").equals("-")&&arq().contains("atalho.renomear="));
    b(Atalhos.Acao.SALVAR).fire();t(KeyCode.ESCAPE);ok("Esc desiste sem fechar",pn()!=null&&b(Atalhos.Acao.SALVAR).getText().equals("Ctrl+S"));
    b(Atalhos.Acao.SALVAR).fire();t(KeyCode.N,true,false,false);ok("Ctrl+N ficou livre para outro",ac("Salvar").equals("Shortcut+N"));t(KeyCode.ESCAPE);ok("Esc fecha e volta ao quadro",pn()==null&&q().isFocused());});
  p.add(()->{ct(KeyCode.G);ok("Ctrl+G abre a pergunta de novo quadro",pergunta().equals("sim"));t(KeyCode.ESCAPE);t(KeyCode.F2);ok("F2 não faz mais nada",pergunta().equals("não"));ct(KeyCode.N);ok("Ctrl+N salva",((Node)c("aviso")).isVisible()&&pergunta().equals("não"));
    t(KeyCode.P);ok("P não é mais nada",q().ferramenta.get()==Ferramenta.SELECIONAR);t(KeyCode.L);ok("L é o lápis",q().ferramenta.get()==Ferramenta.LAPIS);t(KeyCode.ESCAPE);
    var k=(Cartao)q().cartoes().getFirst();k.texto.requestFocus();t(KeyCode.L);ok("escrevendo, L não troca a ferramenta",q().ferramenta.get()==Ferramenta.SELECIONAR&&k.texto.isFocused());ct(KeyCode.DIGIT2);});
  p.add(()->{ok("Ctrl+2 continua trocando",aberto().equals("b"));t(KeyCode.L);ok("no outro quadro também vale",q().ferramenta.get()==Ferramenta.LAPIS);
    var r=new Atalhos(new Preferencias());ok("reabrir mantém",r.escrito(N).equals("Ctrl+G")&&r.escrito(L).equals("L")&&r.escrito(Atalhos.Acao.RENOMEAR).isEmpty()&&r.escrito(Atalhos.Acao.SALVAR).equals("Ctrl+N")&&r.escrito(Atalhos.Acao.ABRIR).equals("Ctrl+O"));
    it("Atalhos…").fire();b(Atalhos.Acao.RENOMEAR).fire();t(KeyCode.F3);t(KeyCode.ESCAPE);});
  p.add(()->{t(KeyCode.F3);ok("quem estava sem atalho e ganhou um funciona",pergunta().equals("sim"));t(KeyCode.ESCAPE);ct(KeyCode.G);ok("e os outros continuam",pergunta().equals("sim"));t(KeyCode.ESCAPE);ct(KeyCode.DIGIT1);ok("e os quadros também",aberto().equals("a"));
    it("Atalhos…").fire();((Button)pn().lookupAll(".button").stream().filter(x->((Button)x).getText().startsWith("Restaurar")).findFirst().get()).fire();ok("restaurar volta tudo",ac("Novo quadro…").equals("Shortcut+N")&&ac("Salvar").equals("Shortcut+S")&&ac("Renomear quadro…").equals("F2")&&ac("Compartilhar no Discord…").equals("-")&&dica(Ferramenta.LAPIS).equals("Lápis (P)")&&!arq().contains("atalho."));setEscuro(true);});
  p.add(()->{foto("atalhos-escuro.png");t(KeyCode.ESCAPE);ct(KeyCode.N);ok("Ctrl+N voltou",pergunta().equals("sim"));t(KeyCode.ESCAPE);
    poe("atalho.novo=Ctrl+J\natalho.salvar=lixo++\natalho.abrir=G\natalho.lapis=V\natalho.imagem=Shortcut+K\natalho.leiame=Shortcut+J\n");var r=new Atalhos(new Preferencias());
    System.out.println("   à mão: "+Arrays.stream(Atalhos.Acao.values()).map(a->a+"="+r.escrito(a)).toList());ok("à mão: aceita Ctrl+J, ignora o inválido e o repetido",r.escrito(N).equals("Ctrl+J")&&r.escrito(Atalhos.Acao.SALVAR).equals("Ctrl+S")&&r.escrito(Atalhos.Acao.ABRIR).equals("Ctrl+O"));
    var v=Arrays.stream(Atalhos.Acao.values()).map(r::escrito).filter(x->!x.isEmpty()).toList();ok("nunca duas ações na mesma tecla",new HashSet<>(v).size()==v.size());ok("fim",true);Platform.exit();});
  var t=new Timeline(new KeyFrame(Duration.millis(400),e->{var r=p.poll();if(r!=null)try{r.run();}catch(Throwable x){x.printStackTrace();ok("exceção",false);Platform.exit();}}));t.setCycleCount(-1);t.play();}
 public static void main(String[] a){launch(a);}}
