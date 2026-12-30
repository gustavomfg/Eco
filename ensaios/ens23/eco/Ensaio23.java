package eco;
import javafx.application.*;import javafx.stage.*;import javafx.scene.*;import javafx.animation.*;import javafx.util.Duration;import javafx.geometry.*;import javafx.scene.control.*;import javafx.scene.input.*;import java.nio.file.*;import java.nio.file.attribute.*;import java.util.*;import java.util.stream.*;
/** Mandar a seleção para outro quadro. */
public class Ensaio23 extends Main{Stage st;Path eco=Path.of(System.getProperty("user.home"),"Eco");
 void ok(String t,boolean b){System.out.println((b?"ok   ":"FALHA ")+t);}
 Object c(String n){try{var f=Main.class.getDeclaredField(n);f.setAccessible(true);return f.get(this);}catch(Exception e){throw new RuntimeException(e);}}
 Quadro q(){return (Quadro)c("quadro");} String aberto(){return ((Pasta)c("pasta")).raiz().getFileName().toString();}
 void tecla(KeyCode k,boolean shift){var alvo=st.getScene().getFocusOwner();for(var tp:List.of(KeyEvent.KEY_PRESSED,KeyEvent.KEY_RELEASED))javafx.event.Event.fireEvent(alvo,new KeyEvent(tp,"","",k,shift,true,false,false));}
 void vai(int i){tecla(KeyCode.valueOf("DIGIT"+i),false);} void manda(int i){tecla(KeyCode.valueOf("DIGIT"+i),true);} void z(){q().requestFocus();tecla(KeyCode.Z,false);}
 String aviso(){var a=(Parent)c("aviso");return a.isVisible()?a.getChildrenUnmodifiable().stream().filter(x->x instanceof Label).map(x->((Label)x).getText()).collect(Collectors.joining()):"";}
 Cartao ct(String t){return q().cartoes().stream().map(n->(Cartao)n).filter(x->x.texto.getText().equals(t)).findFirst().orElse(null);}
 <T> List<T> f(Class<T> k){return q().formas().stream().filter(k::isInstance).map(k::cast).toList();}
 void foto(String n){try{var i=st.getScene().snapshot(null);int w=(int)i.getWidth(),h=(int)i.getHeight();var b=new java.awt.image.BufferedImage(w,h,1);for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,i.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(b,"png",new java.io.File(System.getProperty("fotos"),n));}catch(Exception e){throw new RuntimeException(e);}}
 /** Tudo de um quadro no disco, menos a lixeira e a data das posições. */
 String disco(String q){try(var s=Files.list(eco.resolve(q))){var r=new TreeMap<String,String>();for(Path p:s.toList())if(Files.isRegularFile(p))r.put(p.getFileName().toString(),Files.readString(p).lines().filter(l->!l.startsWith("#")).sorted().collect(Collectors.joining("\n")));return r.toString();}catch(Exception e){throw new RuntimeException(e);}}
 void modo(String q,String m){try{Files.setPosixFilePermissions(eco.resolve(q),PosixFilePermissions.fromString(m));}catch(Exception e){throw new RuntimeException(e);}}
 String antesB,antesA,meioA; double dx,dy;
 Seta seta(Alvo de,Alvo ate){for(var s:f(Seta.class)){var i=s.ancora(false);var j=s.ancora(true);if((i==null?null:i.alvo())==de&&(j==null?null:j.alvo())==ate)return s;}return null;}
 public void start(Stage s)throws java.io.IOException{super.start(s);st=s;var p=new ArrayDeque<Runnable>();
  p.add(()->{manda(2);});
  p.add(()->{ok("sem seleção avisa: "+aviso(),aviso().startsWith("Selecione antes"));q().salvar();antesA=disco("a");antesB=disco("b");
    ok("há seta um→dois, um→três e ret→texto",seta(ct("um"),ct("dois"))!=null&&seta(ct("um"),ct("três"))!=null&&seta(f(Retangulo.class).getFirst(),f(Texto.class).getFirst())!=null);
    dx=ct("dois").caixa().getMinX()-ct("um").caixa().getMinX();dy=ct("dois").caixa().getMinY()-ct("um").caixa().getMinY();
    var l=new ArrayList<Alvo>(List.of(ct("dois"),ct("um")));l.add(f(Retangulo.class).getFirst());l.add(f(Texto.class).getFirst());l.add(f(Traco.class).getFirst());l.add(seta(ct("um"),ct("três")));q().escolher(l);manda(2);});
  p.add(()->{ok("foram os 6 e as 2 setas de dentro: "+aviso(),aviso().equals("8 itens mandados para “b”"));ok("saíram daqui; fica o três",q().cartoes().size()==1&&q().formas().isEmpty()&&aberto().equals("a"));
    q().salvar();meioA=disco("a");ok("e do disco",!meioA.contains("um")&&meioA.contains("três"));ok("os originais estão na lixeira",lix("a")==2);z();});
  p.add(()->{q().salvar();ok("Ctrl+Z: a volta ao que era",disco("a").equals(antesA));if(!disco("a").equals(antesA))System.out.println(antesA+"\n---\n"+disco("a"));ok("e b também",disco("b").equals(antesB));ok("selecionados de novo",q().selecionados().size()==8);manda(2);});
  p.add(()->{ok("mandou outra vez",q().cartoes().size()==1);foto("mandar-a.png");vai(2);});
  p.add(()->{ok("abriu b com tudo",aberto().equals("b")&&q().cartoes().size()==3&&q().formas().size()==7);var u=ct("um");var d=ct("dois");
    ok("mesmo arranjo e tamanho",Math.abs(d.caixa().getMinX()-u.caixa().getMinX()-dx)<.1&&Math.abs(d.caixa().getMinY()-u.caixa().getMinY()-dy)<.1&&u.caixa().getWidth()==300);
    ok("seta um→dois ligada",seta(u,d)!=null);ok("a que ia ao três ficou com a ponta solta",seta(u,null)!=null);ok("ret→texto ligada",f(Retangulo.class).stream().anyMatch(r->seta(r,f(Texto.class).getFirst())!=null));
    ok("pincel do traço",f(Traco.class).stream().anyMatch(t->t.pincel.get().grossura()==8));
    var velho=ct("já estava").caixa();ok("sem cobrir o que havia",q().selecionados().stream().noneMatch(a->a.caixa().intersects(velho)));
    ok("chegaram selecionados: "+q().selecionados().size(),q().selecionados().size()==8);boolean v=q().selecionados().stream().allMatch(a->{var b=((Node)a).localToScene(((Node)a).getBoundsInLocal());return b.getMinX()>=0&&b.getMinY()>=0&&b.getMaxX()<=1200&&b.getMaxY()<=800;});ok("e à vista",v);foto("mandar-b.png");
    String d1=disco("b");q().salvar();ok("abrir não muda o arquivo",disco("b").equals(d1));if(!disco("b").equals(d1)){var A=d1.split("\n");var B=disco("b").split("\n");for(int i=0;i<Math.min(A.length,B.length);i++)if(!A[i].equals(B[i]))System.out.println("- "+A[i]+"\n+ "+B[i]);}z();ok("aqui não há o que desfazer",q().cartoes().size()==3);vai(1);});
  p.add(()->{ok("voltou a a",aberto().equals("a"));ct("três").texto.requestFocus();manda(3);});
  p.add(()->{ok("escrevendo, manda o cartão: "+aviso(),aviso().equals("1 item mandado para “c”")&&q().cartoes().isEmpty());try{Files.writeString(eco.resolve("c/cartao-1.md"),"mexeram");}catch(Exception e){throw new RuntimeException(e);}z();ok("destino mudou por fora: não desfaz e avisa: "+aviso(),q().cartoes().isEmpty()&&aviso().contains("mudou depois"));
    try{Files.writeString(eco.resolve("c/cartao-1.md"),"três");}catch(Exception e){throw new RuntimeException(e);}z();ok("sem a mudança, desfaz",ct("três")!=null&&!Files.exists(eco.resolve("c/cartao-1.md")));
    modo("c","r-xr-xr-x");q().escolher(List.of(ct("três")));String x=disco("a");manda(3);ok("destino sem permissão: fica aqui e avisa: "+aviso(),ct("três")!=null&&disco("a").equals(x)&&aviso().startsWith("Não consegui mandar"));modo("c","rwxr-xr-x");
    ok("nada ficou em c",disco("c").equals("{}")||!disco("c").contains("cartao"));
    modo("a","r-xr-xr-x");q().escolher(List.of(ct("três")));manda(3);ok("daqui não sai: não duplica: "+aviso(),ct("três")!=null&&!disco("c").contains("três"));modo("a","rwxr-xr-x");
    q().escolher(List.of(ct("três")));manda(3);});
  p.add(()->{vai(3);ok("em quadro vazio, começa no alto à esquerda",ct("três").caixa().getMinX()==60&&ct("três").caixa().getMinY()==80);manda(3);ok("para ele mesmo não faz nada",ct("três")!=null);
    var m=(Menu)c("mandar");ok("submenu sem o aberto: "+m.getItems().stream().map(MenuItem::getText).toList(),m.getItems().stream().map(MenuItem::getText).toList().equals(List.of("a","b","e_v")));
    q().escolher(List.of(ct("três")));m.getItems().getLast().fire();ok("pelo menu também",ct("três")==null&&disco("e_v").contains("três"));try{Files.delete(eco.resolve("b/desenho.svg"));}catch(Exception e){}
    vai(4);ok("chegou",ct("três")!=null);try(var w=Files.walk(eco.resolve("c"))){for(Path x:w.sorted(Comparator.reverseOrder()).toList())Files.delete(x);}catch(Exception e){throw new RuntimeException(e);}manda(3);ok("destino sumiu: avisa e fica: "+aviso(),ct("três")!=null&&aviso().contains("não está mais")&&!Files.exists(eco.resolve("c")));});
  p.add(()->{ok("fim",true);Platform.exit();});
  var t=new Timeline(new KeyFrame(Duration.millis(400),e->{var r=p.poll();if(r!=null)try{r.run();}catch(Throwable x){x.printStackTrace();ok("exceção",false);Platform.exit();}}));t.setCycleCount(-1);t.play();}
 long lix(String q){try(var s=Files.list(eco.resolve(q).resolve("lixeira"))){return s.count();}catch(Exception e){return -1;}}
 public static void main(String[] a){launch(a);}}
