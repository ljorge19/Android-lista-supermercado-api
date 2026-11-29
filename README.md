# Lista de supermercado — API

API Java 21 com Spring Boot 4.1.3 e MongoDB. O projeto Android é independente.

## Executar localmente

Configure `MONGODB_URI` no ambiente com a URI completa do MongoDB, incluindo o
nome do banco. Não coloque credenciais no código nem nos comandos abaixo.
Opcionalmente defina `PORT`; o padrão é 8080.

```sh
mvn clean test
mvn clean package
java -jar target/android.api-0.0.1-SNAPSHOT.jar
```

O health check é `GET /health`. `POST /user` cadastra login, nome e senha;
o servidor armazena a senha com BCrypt. Use autenticação HTTP Basic sobre HTTPS
para `GET /user/me` e para todas as rotas `/lista`. Cada lista é associada ao ID
do usuário autenticado. As antigas rotas públicas de consulta e alteração de
usuários não estão mais disponíveis, e versões anteriores da APK são
incompatíveis com esta API.

Esta versão não migra contas antigas com senha em texto puro nem atribui listas
antigas a usuários. Faça backup antes de limpar o banco, caso os dados sejam
necessários. O índice único de login é criado automaticamente; logins duplicados
preexistentes precisam ser resolvidos antes da atualização.

## Render com Docker

Crie um **Web Service**, selecione **Docker** e aponte para o `Dockerfile` da
raiz. O Render constrói a imagem pelo Dockerfile e usa seu `ENTRYPOINT`;
não é necessário preencher comandos de build ou start separados.

- Configure `MONGODB_URI` nas variáveis de ambiente do serviço com a URI
  completa do Atlas, incluindo o banco; cadastre-a somente no painel do Render.
- Configure `/health` como health check. O serviço lê `PORT` fornecida pelo
  Render e escuta em todas as interfaces.
- No Atlas, configure acesso de rede adequado e um usuário de banco com as
  permissões necessárias. Teste a conectividade antes de colocar em produção.
- O health check verifica a aplicação, não a conectividade com o banco.

Para build local de imagem: `docker build -t lista-api .`. Para execução,
forneça `MONGODB_URI` ao contêiner usando seu gerenciador de segredos ou
`--env MONGODB_URI`, sem incluí-la literalmente no comando.
