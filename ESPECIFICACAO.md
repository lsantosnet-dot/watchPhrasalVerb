# Phrasal verb do momento: especificação

App pessoal para Galaxy Watch 9. Mostra um phrasal verb por vez no mostrador e, com um toque, abre o cartão para responder **Sei** ou **Não sei**. A repetição espaçada decide quando cada um volta.

## 1. Escopo

**Entra na versão 1**

- App no relógio com três telas: pergunta, resposta e fim.
- Lista fixa de 500 phrasal verbs, embutida no app (`phrasal_verbs.json`).
- Repetição espaçada, com até 5 verbos novos por dia.
- Complicação para o mostrador, em tamanho largo e pequeno.
- Widget na lista que aparece ao deslizar o mostrador.

**Não entra**

- App de celular, internet, conta, sincronização ou publicação na Play Store.
- Mostrador próprio: o app funciona dentro do mostrador que o usuário já usa.
- Edição da lista no relógio, notificações, áudio e tela de ajustes.

## 2. Base técnica

| Item | Escolha |
|---|---|
| Linguagem | Kotlin, módulo único `app`, somente Wear OS |
| Pacote | `dev.leo.phrasalverb` |
| Interface | Compose para Wear OS, Material 3 |
| Dados | Room (com KSP) para o progresso; JSON em `assets` para os cartões |
| minSdk | 34 |
| compileSdk / targetSdk | Mais recente estável instalado; ver nota sobre o widget |
| Permissões | Nenhuma. Não declarar `INTERNET` |
| Dependências manuais | Injeção por construtor; sem Hilt |

Versões consultadas em 23/12/2026. Confira se há correção mais nova antes de fixar, sem trocar de versão estável para alfa:

- `androidx.wear.compose:compose-material3` e `compose-foundation`: 1.7.2
- `androidx.wear.watchface:watchface-complications-data-source-ktx`: 1.3.0
- `androidx.glance.wear:wear` e `wear-core`: 1.0.0-alpha24 (só existe em alfa)

**Nota sobre o widget:** as notas da biblioteca citam `compileSdk` 37.1 a partir da alpha18. Se isso conflitar com o Android Gradle Plugin instalado, resolva na Fase 3, sem travar as anteriores.

No manifesto: `<uses-feature android:name="android.hardware.type.watch" />` e `com.google.android.wearable.standalone` com valor `true`.

## 3. Dados

### 3.1 Cartões

`app/src/main/assets/phrasal_verbs.json` é uma lista de 500 objetos:

```json
{"id": 1, "verbo": "put", "particula": "off", "frase": "They put off the meeting again.", "sentido": "adiar", "traducao": "Adiaram a reunião de novo."}
```

- A ordem do arquivo é a ordem em que os verbos novos aparecem.
- O `id` é permanente. Correções de texto mantêm o `id`; verbos novos vão para o fim, com `id` novo. Assim, o progresso não se perde.
- `particula` pode ter mais de uma palavra ("up with").
- Não reescreva, reordene nem gere cartões. Se achar um erro, aponte.

### 3.2 Progresso

Tabela Room `progresso`, com uma linha por cartão já apresentado:

| Campo | Tipo | Uso |
|---|---|---|
| `cartaoId` | Int, chave | `id` do JSON |
| `nivel` | Int | 0 a 4 |
| `venceEm` | Long | Dia da próxima revisão (`LocalDate.toEpochDay()`) |
| `introduzidoEm` | Long | Dia em que apareceu pela primeira vez |
| `repetirEm` | Long? | Ordem de volta na rodada de hoje; nulo se não errou |
| `acertos` / `erros` | Int | Contadores simples |

A linha é criada na **primeira resposta**, não ao exibir o cartão. Datas usam o dia local do relógio.

## 4. Repetição espaçada

Função pura, sem dependência de Android, que recebe o estado e o dia de hoje.

| Resposta | Novo nível | Volta |
|---|---|---|
| **Sei** | nível + 1, até o máximo de 4 | 3, 7, 16 ou 35 dias (níveis 1, 2, 3 e 4) |
| **Não sei** | 0 | Ainda hoje, no fim da rodada |
| **Errei** (após Sei) | 0 | Ainda hoje, no fim da rodada |

- Um cartão novo começa no nível 0. No primeiro **Sei**, vai ao nível 1 e volta em 3 dias.
- No nível 4, cada novo **Sei** repete o intervalo de 35 dias.
- **Errei** desfaz o **Sei** que acabou de ser dado: o acerto não conta e entra um erro.
- Ao acertar um cartão que estava repetindo hoje, `repetirEm` volta a ser nulo.

### Fila do dia

Calcule nesta ordem:

1. Revisões vencidas (`venceEm <= hoje`) com `repetirEm` nulo, da mais atrasada para a mais recente; empate pelo `id`.
2. Verbos novos na ordem do JSON, até `NOVOS_POR_DIA = 5`, descontando os que já têm `introduzidoEm = hoje`.
3. Cartões errados hoje, por ordem de `repetirEm`.

Regras:

- A fila sai sempre do banco. Fechar o app no meio não perde nem duplica respostas.
- `repetirEm` de um dia anterior é ignorado: o cartão entra como revisão vencida.
- Dias sem uso não acumulam verbos novos: o limite é sempre 5 por dia.
- O contador "Faltam N" é o tamanho da fila inteira, incluindo o cartão atual.

Com 5 por dia, os 500 verbos são apresentados em 100 dias de uso.

## 5. Telas do app

Use o protótipo como referência visual. Fundo preto, texto claro, conteúdo centralizado e dentro da área segura da tela redonda.

| Uso | Cor |
|---|---|
| Fundo | `#000000` |
| Texto | `#F6F4FB` |
| Texto secundário | `#B8B2CC` |
| Partícula e botão principal | `#6BE8B4` |
| Texto sobre o verde | `#062116` |
| Botão secundário | `#25213A` |

Fonte: Bricolage Grotesque (licença OFL), embutida em `res/font`. Se não estiver disponível no ambiente, use a fonte do sistema e avise.

### 5.1 Pergunta

- Topo: "Faltam 3" ou "Falta 1".
- Verbo em destaque; partícula em verde na linha de baixo.
- Frase de exemplo em inglês, em até 3 linhas.
- Botões **Não sei** e **Sei**, lado a lado, com pelo menos 48 dp de altura.
- O significado não aparece aqui.

### 5.2 Resposta

- Verbo e partícula em uma linha, menores.
- `sentido` em destaque e `traducao` abaixo.
- Quando volta: "Volta em 7 dias" ou "Volta ainda hoje".
- Depois de **Sei**: botões **Errei** e **Próximo**. Depois de **Não sei** ou **Errei**: só **Próximo**.
- Após tocar em **Errei**, a tela continua aberta e o texto muda para "Volta ainda hoje".

### 5.3 Fim

- "Por hoje é só".
- "O próximo cartão aparece amanhã" ou "em N dias". Enquanto houver verbos novos, a resposta é sempre amanhã.
- Botão **Fechar**, que encerra o app.
- Aparece também quando o app é aberto sem nada para revisar.

### 5.4 Comportamento

- A resposta é gravada no toque, antes de mudar de tela. Toques repetidos no mesmo botão contam uma vez só.
- Deslizar para a direita fecha o app.
- Se o sistema recriar a tela, ela volta ao mesmo cartão e ao mesmo estado.
- Se o dia virar com o app aberto, recalcule a fila no próximo **Próximo**.
- Textos de interface em `strings.xml`, em português. Verbo e frase marcados como inglês para o TalkBack.
- Com a fonte do sistema no maior tamanho, a tela rola em vez de cortar texto ou botões.

## 6. Complicação

Serviço com `SuspendingComplicationDataSourceService`, tipos `LONG_TEXT` e `SHORT_TEXT`.

| Situação | `LONG_TEXT` (largo) | `SHORT_TEXT` (pequeno) |
|---|---|---|
| Há cartões, nome com até 7 caracteres | "put off" + "3 para revisar" | "put off" |
| Há cartões, nome mais longo | "fall through" + "3 para revisar" | "3", com o título "verbos" |
| Nada para hoje | "Em dia" + "próximo amanhã" | "Em dia" |

- O limite de 7 conta o espaço entre verbo e partícula. Na lista atual, 123 dos 500 cabem.
- Mostra o primeiro cartão da fila, o mesmo que o app abre.
- O toque abre a `MainActivity` por `PendingIntent` com `FLAG_IMMUTABLE`.
- Implemente `getPreviewData` com "put off" e "3 para revisar".
- `contentDescription` diz o verbo completo e a quantidade, inclusive no tamanho pequeno.
- As cores são do mostrador, não do app: a partícula verde não é garantida aqui.

**Atualização**

- Ao sair do app (`onStop`), se alguma resposta foi dada, chame `ComplicationDataSourceUpdateRequester`. Não peça atualização a cada resposta: a documentação recomenda, em média, no máximo uma a cada 5 minutos.
- `UPDATE_PERIOD_SECONDS = 3600`, para a virada do dia aparecer sem abrir o app.

## 7. Widget

O Galaxy Watch 9 usa Wear OS 7, em que os tiles de tela cheia deram lugar aos Wear Widgets. A documentação recomenda um único serviço de widget para apps novos.

- Estenda `GlanceWearWidgetService`, com o tamanho `LARGE`.
- Declare os dois filtros: `androidx.glance.wear.action.BIND_WIDGET_PROVIDER` e `androidx.wear.tiles.action.BIND_TILE_PROVIDER`.
- Declare `tiles_schema_major_version = 1` e `tiles_schema_minor_version = 600`.
- Conteúdo: "3 para revisar", verbo com a partícula em verde e a frase de exemplo.
- Todo o widget é clicável e abre o app na pergunta. Se o espaço permitir, inclua o botão **Responder**.
- Sem cartões: "Em dia" e quando vem o próximo.
- Atualize nos mesmos momentos da complicação.

**Diferença do protótipo:** lá o tile ocupa a tela inteira. No Watch 9, o widget é um cartão de altura parcial. Adapte o conteúdo ao espaço e, se faltar, corte primeiro a frase.

A biblioteca é alfa. Antes de escrever código, leia o guia e o exemplo oficial, porque os nomes da API podem ter mudado:

- https://developer.android.com/training/wearables/widgets/get_started
- https://developer.android.com/training/wearables/widgets/migration
- https://github.com/android/wear-os-samples/tree/main/WearWidget

Isole tudo no pacote `widget`. Se não funcionar no relógio, remova-o do manifesto e entregue o app com a complicação.

## 8. Organização

```
app/src/main/
  assets/phrasal_verbs.json
  java/dev/leo/phrasalverb/
    dados/         Cartao, leitura do JSON, Room, Repositorio
    dominio/       Agendador, FilaDoDia, Resumo
    tela/          MainActivity, CartaoViewModel, telas
    complicacao/   PhrasalComplicationService
    widget/        PhrasalWidgetService
```

- `dominio` não importa nada de Android.
- App, complicação e widget usam o mesmo `Resumo` (cartão da vez, quantidade e próximo dia).
- O dia atual vem de um `Clock` recebido por construtor, nunca de `LocalDate.now()` solto no código.

## 9. Fases

Pare ao fim de cada fase, mostre o resultado e espere aprovação. Faça um commit por fase.

### Fase 1: app

Dados, repetição espaçada e as três telas.

**Pronto quando:**

- [ ] O app abre direto na pergunta "put off" na primeira vez, com "Faltam 5".
- [ ] Responder os 5 leva à tela de fim.
- [ ] Fechar o app à força no meio mantém o progresso.
- [ ] Os testes da seção 10 passam.
- [ ] O app roda no Galaxy Watch 9, sem texto ou botão cortado.

### Fase 2: complicação

**Pronto quando:**

- [ ] Ela aparece na lista de complicações de um mostrador compatível.
- [ ] O toque abre o mesmo cartão mostrado.
- [ ] Depois de responder e sair, o mostrador mostra o próximo cartão.
- [ ] Verbos longos mostram a quantidade no espaço pequeno.

### Fase 3: widget

**Pronto quando:**

- [ ] Ele pode ser adicionado no relógio e abre o app no cartão certo.
- [ ] O conteúdo acompanha o da complicação.

## 10. Testes

**JSON**

- 500 itens, `id` de 1 a 500 sem repetição, nenhum campo vazio.
- Nenhum par verbo + partícula repetido.

**Agendador**

- **Sei** repetido leva a 3, 7, 16, 35 e 35 dias.
- **Não sei** em qualquer nível zera o nível e volta hoje.
- **Sei** seguido de **Errei** termina com um erro e nenhum acerto a mais.

**Fila**

- Primeiro dia: 5 novos. Mesmo dia, depois de responder os 5: nenhum novo.
- Dia seguinte: até 5 novos, além das revisões vencidas.
- Errar um cartão o coloca depois dos outros; errar dois mantém a ordem dos erros.
- Dez dias sem abrir: 5 novos, não 50.
- Cartão errado ontem e não repetido aparece hoje como revisão.
- Com os 500 apresentados e nada vencido, a fila fica vazia e o próximo dia é o menor `venceEm`.

**No relógio**

- Virada do dia, reinício do relógio e maior tamanho de fonte.

## 11. Limitações conhecidas

- **Espaço no mostrador:** nem todo mostrador da Samsung aceita complicações de outros apps ou tem espaço largo. Teste no que você usa.
- **Desinstalar apaga o progresso:** atualize com `adb install -r`, sempre com a mesma chave de assinatura.
- **Mudanças no banco:** depois que o app estiver em uso, toda mudança no Room precisa de migração. Não use migração destrutiva.

## 12. Primeiro comando para o Claude Code

> Leia ESPECIFICACAO.md inteiro. Copie phrasal_verbs.json para app/src/main/assets, sem alterar o conteúdo. Verifique as versões do Android Studio, do Gradle e do SDK instaladas e me diga se algo conflita com a especificação. Depois, proponha o plano da Fase 1 e espere minha aprovação antes de escrever código.
