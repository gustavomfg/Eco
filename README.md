# Eco

Um quadro infinito para estudos e projetos, com visual limpo inspirado no
Excalidraw. Cada cartão é um arquivo `.md` comum na sua pasta.

Em construção. Mais adiante: desenho, vários quadros, GitHub e IA sobre o
conteúdo do quadro.

## Rodar

Precisa de Java 27.

```sh
./mvnw javafx:run
```

## Usar

| Ação | Como |
|---|---|
| Mover o quadro | arrastar o fundo |
| Zoom | scroll |
| Voltar ao início | `0` |
| Criar cartão | dois cliques no fundo |
| Mover cartão | arrastar pela barra |
| Sair do texto | `Esc` |
| Apagar cartão | `×` na barra, ou `Delete` com o cartão selecionado |
| Lápis | `P`, e arrastar; risca também por cima dos cartões |
| Voltar à seleção | `V` ou `Esc` |
| Mover ou apagar um traço | na seleção: arrastar, ou clicar e `Delete` |
| Desfazer | `Ctrl+Z` fora do texto (traços e cartões apagados) |
| Abrir outra pasta como quadro | menu `☰`, ou `Ctrl+O` |
| Salvar já | menu, ou `Ctrl+S` (o Eco também salva sozinho) |
| Exportar imagem (PNG) | menu, ou `Ctrl+Shift+E` |
| Tema e fundo | menu |

## Onde fica

Em `~/Eco/meu-quadro`, ou na pasta que você abrir, salvo sozinho: um `.md` por cartão e as posições em
`posicoes.properties`. Os traços do lápis ficam em `desenho.svg`. Os cartões que você apaga vão para a pasta `lixeira`, ali dentro.

O último quadro, o tema e o fundo ficam em `~/.config/eco/eco.properties`.

O Eco anterior, um agente de voz e terminal, está na tag `eco-agente`.

## Licença

[MIT](LICENSE)
