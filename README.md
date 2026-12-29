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
| Desfazer o apagar | `Ctrl+Z` fora do texto |

## Onde fica

Em `~/Eco/meu-quadro`, salvo sozinho: um `.md` por cartão e as posições em
`posicoes.properties`. O que você apaga vai para a pasta `lixeira`, ali dentro.

O Eco anterior, um agente de voz e terminal, está na tag `eco-agente`.

## Licença

[MIT](LICENSE)
