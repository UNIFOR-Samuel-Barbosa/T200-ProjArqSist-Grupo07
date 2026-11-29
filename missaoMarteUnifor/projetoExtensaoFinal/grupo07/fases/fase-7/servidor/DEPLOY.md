# Publicar o servidor (Fase 6)

Este guia coloca o servidor do Missão Marte em um endereço que o celular alcança. Nada aqui foi executado
pelo grupo em uma hospedagem real: veja a seção "O que foi e o que não foi verificado" no tutorial da fase.

## 1. Variáveis de ambiente

| Variável | Para que serve | Padrão |
|---|---|---|
| `MISSAOMARTE_JWT_SEGREDO` | Segredo que assina os tokens. **Obrigatório em produção**: pelo menos 32 bytes aleatórios. Sem ela o servidor usa um segredo novo a cada execução e todos os logins caem ao reiniciar. | aleatório por execução |
| `SERVIDOR_ENDERECO` | Interface onde escuta. No contêiner já é `0.0.0.0`. | `127.0.0.1` |
| `SERVIDOR_PORTA` ou `PORT` | Porta. Hospedagens entregam `PORT`; `SERVIDOR_PORTA` vence se as duas existirem. | `8080` |
| `MISSAOMARTE_DADOS` | Pasta do banco H2. No contêiner é `/dados`. | `./dados` |

Gerar um segredo (qualquer um dos dois):

```bash
openssl rand -base64 48
```

```powershell
[Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }) -as [byte[]])
```

O segredo nunca vai para o Git, para a imagem nem para o cliente. Quem o tem consegue forjar tokens.

## 2. Docker

```bash
cd servidor
docker build -t missaomarte-servidor .
docker run --rm -p 8080:8080 \
  -e MISSAOMARTE_JWT_SEGREDO="$(openssl rand -base64 48)" \
  -v missaomarte-dados:/dados \
  missaomarte-servidor
```

Conferir: `curl http://localhost:8080/api/saude` deve devolver `{"status":"ok"}`.

O volume `missaomarte-dados` guarda o banco; sem ele, o ranking some quando o contêiner é recriado.
Para parar sem perder gravações em andamento, use `docker stop` (o servidor termina as requisições abertas
por até 20 s: encerramento gracioso).

## 3. Hospedagem (Render, Railway, Fly.io...)

1. Aponte a hospedagem para a pasta `servidor` (ela detecta o `Dockerfile`).
2. Defina `MISSAOMARTE_JWT_SEGREDO` no painel de variáveis (não no repositório).
3. Health check: caminho `/api/saude`.
4. A hospedagem entrega `PORT`; o servidor já a lê.
5. Persistência: planos gratuitos costumam ter disco **efêmero** (o banco H2 some a cada reinício). Para
   guardar o ranking, anexe um disco/volume em `/dados` ou troque o H2 por um banco gerenciado.

## 4. HTTPS é obrigatório fora da rede local

O servidor fala HTTP puro. Na internet, coloque-o atrás de HTTPS (as hospedagens acima já terminam o TLS e
repassam para a porta interna). Sem HTTPS, senha e token trafegam sem criptografia e o APK **release** nem
consegue conectar (ele bloqueia HTTP). O jogo avisa na tela Servidor quando o endereço é público e usa HTTP.

## 5. Apontar o jogo para o servidor publicado

- No jogo (desktop ou celular): menu → **Servidor** → endereço, porta e HTTPS → **Testar conexão** → **Salvar**.
- Ou gerar o APK já apontando para ele: `./gradlew :android:assembleDebug -PservidorPadrao=https://meu-servidor.exemplo.com`.

## 6. Checklist antes de compartilhar o endereço

- [ ] `MISSAOMARTE_JWT_SEGREDO` definido na hospedagem e fora do Git.
- [ ] `/api/saude` responde `ok` pelo endereço público.
- [ ] Acesso por HTTPS funcionando.
- [ ] Volume/disco em `/dados` (se quiser manter o ranking entre reinícios).
- [ ] Cadastro e login testados pelo jogo no celular.
