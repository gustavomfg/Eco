# Eco

Um quadro infinito para estudos e projetos, com visual limpo inspirado no
Excalidraw. Cada cartão é um arquivo `.md` comum na sua pasta.

Dá para desenhar, ligar cartões com setas, ter vários quadros, guardar cada um no
GitHub e perguntar à IA sobre o que está selecionado.

![Um quadro com cartões de estudo ligados por setas, desenhos e um texto solto](docs/quadro.png)

Também no tema escuro:

![O mesmo quadro no tema escuro](docs/quadro-escuro.png)

## Rodar

Precisa de Java 27.

```sh
./mvnw javafx:run
```

Para conferir se tudo continua funcionando: `./ensaios/rodar.sh`. Leva cerca de um minuto, não abre janela e
não mexe nos seus quadros.

## Usar

| Ação | Como |
|---|---|
| Mover o quadro | arrastar o fundo |
| Zoom | scroll |
| Voltar ao início | `0` |
| Criar cartão | dois cliques no fundo |
| Título e negrito no cartão | `# Título` e `**negrito**`; aparecem formatados fora da edição |
| Mover cartão | arrastar pela barra |
| Sair do texto | `Esc` |
| Apagar cartão | `×` na barra, ou `Delete` com o cartão selecionado |
| Lápis | `P`, e arrastar; risca também por cima dos cartões |
| Voltar à seleção | `V` ou `Esc` |
| Retângulo e seta | `R` ou `A`, e arrastar |
| Espessura e ponta | barra que aparece ao desenhar ou com um desenho selecionado |
| Redimensionar um cartão ou desenho | clicar nele e puxar um canto ou lado; `Shift` no canto mantém a proporção |
| Selecionar vários | `Shift` + clique em cada um, ou `Shift` + arrastar no vazio; depois dá para mover ou apagar juntos |
| Mudar uma seta | clicar nela e arrastar a bolinha de uma ponta; `Shift` trava o ângulo |
| Ligar com uma seta | soltar a ponta em cima de um cartão ou desenho: ela gruda e acompanha; `Ctrl` não deixa grudar |
| Texto solto | `T` e clicar; `Esc` ou clicar fora termina, dois cliques editam |
| Mover ou apagar um desenho | na seleção: arrastar pela linha, ou clicar e `Delete` |
| Desfazer | `Ctrl+Z` fora do texto (desenhar, mover, redimensionar, apagar) |
| Trocar de quadro | "Quadros", na barra da esquerda, ou `Ctrl+1` a `Ctrl+9`, na ordem da lista |
| Mandar a seleção para outro quadro | "Quadros", ou `Ctrl+Shift+1` a `Ctrl+Shift+9`; `Ctrl+Z` traz de volta |
| Criar ou renomear um quadro | "Quadros", ou `Ctrl+N` e `F2` |
| Apagar um quadro | "Quadros"; vai para `~/Eco/.lixeira`, e "Quadros apagados" traz de volta |
| Abrir outra pasta como quadro | "Quadros", ou `Ctrl+O` |
| Salvar já | "Quadros", ou `Ctrl+S` (o Eco também salva sozinho) |
| Exportar imagem (PNG) | "Exportar", na barra da esquerda, ou `Ctrl+Shift+E` |
| Exportar como README | "Exportar", ou `Ctrl+Shift+R`: cria `README.md` e `quadro.png` na pasta do quadro |
| Perguntar à IA | selecionar os textos e o ícone da estrela, ou `Ctrl+K`; veja abaixo |
| Enviar e puxar do GitHub | "GitHub e Discord", na barra da esquerda; veja abaixo |
| Compartilhar no Discord | "GitHub e Discord"; veja abaixo |
| Tema e fundo | "Ajustes", na barra da esquerda |
| Trocar os atalhos | "Ajustes", em "Atalhos…"; a tabela mostra os que vêm com o Eco |

## Perguntar à IA

O painel mostra por inteiro os textos selecionados, dos cartões e soltos: só eles e a pergunta são enviados. Cada
parte da resposta traz o trecho de onde saiu, conferido pelo Eco no cartão; clicar nele leva até lá. O que não tem
trecho verdadeiro aparece como "sem fonte". "Guardar como cartão" põe a resposta no quadro, com uma seta para cada fonte.

![O painel da IA ao lado do quadro, com dois cartões selecionados e o trecho de cada um na resposta](docs/perguntar.png)

*A resposta da imagem é um exemplo, escrito para mostrar o painel.*

- Usa o Gemini, com uma chave gratuita de [aistudio.google.com](https://aistudio.google.com/apikey). No uso gratuito,
  o Google pode usar os textos enviados, e pessoas podem ler: nada pessoal ou de trabalho.
- A chave fica no cofre de senhas do sistema, pelo programa `secret-tool` (pacote libsecret). Sem ele, vale a variável
  `GEMINI_API_KEY`.
- O modelo é o `gemini-3.5-flash-lite`. Para usar outro, feche o Eco e ponha, por exemplo,
  `gemini.modelo=gemini-3.8-flash` em `~/.config/eco/eco.properties`.

## GitHub

Precisa do `git` e do [`gh`](https://cli.github.com), com o login feito por `gh auth login`. O Eco não lê nem
guarda a senha: quem fala com o GitHub é o `gh`.

- Cada quadro tem o próprio repositório, criado **privado**. Antes do primeiro envio, o Eco mostra o que vai subir.
- Só sobem os cartões, os desenhos, as posições, o README e a imagem. A `lixeira` e qualquer outro arquivo ficam de fora.
- Se o quadro mudou aqui e no GitHub, puxar deixa o daqui como está e traz a outra versão como um quadro separado.

## Discord

"Compartilhar no Discord…", em "GitHub e Discord", na barra da esquerda, mostra uma prévia da imagem e do texto que
vão. Com algo selecionado, vai só a seleção; sem nada, o quadro inteiro. Só o botão "Enviar" envia.

- Usa um webhook: nas configurações do canal, em Integrações, crie um e copie o link. Quem tem o link pode postar no canal.
- O link e o apelido que você dá ao canal ficam no cofre de senhas do sistema, pelo programa `secret-tool`. O Eco nunca
  os grava em arquivo.
- Os textos dos cartões e soltos só vão se você marcar. Um `@everyone` no texto não chama ninguém.
- Depois de enviar, dá para apagar a mensagem enquanto o painel está aberto.
- O Eco se identifica ao Discord com o endereço deste repositório e a versão, como o Discord pede.

## Onde fica

Cada pasta dentro de `~/Eco` é um quadro, e renomear o quadro renomeia a pasta. Dá para abrir uma de outro lugar também.
Tudo é salvo sozinho: um `.md` por cartão e as posições e tamanhos em
`posicoes.properties`. Os desenhos ficam em `desenho.svg`. Os cartões que você apaga vão para a pasta `lixeira`, ali dentro.

O último quadro, o tema e o fundo ficam em `~/.config/eco/eco.properties`.

O Eco anterior, um agente de voz e terminal, está na tag `eco-agente`.

O que vem por aí está no [plano](PLANO.md).

## Licença

[MIT](LICENSE)
