# Deploy (planos gratuitos)

```
navegador → Vercel (Next.js, proxy /api) → Render (API Spring, Docker) → Neon (Postgres)
                                              ↑ ping a cada 10 min: GitHub Actions → GET /api/saude
```

O navegador só conversa com o domínio da Vercel: o `next.config.ts` repassa `/api/*` para `API_URL`. Por isso o cookie `sessao` (HttpOnly, SameSite=Lax, Secure) é first-party e o CORS quase não entra em jogo.

## Neon (banco)

- Projeto `paulo-personal`, região **AWS US East 2 (Ohio)**, branch `production`, banco `neondb`.
- Use a connection string **direta** (sem `-pooler`). O Flyway usa advisory locks de sessão, que não funcionam bem com o pooler em modo transação. Um único serviço com pool de 5 conexões cabe com folga no limite de conexões diretas.
- Formato JDBC: `jdbc:postgresql://<host>/neondb?sslmode=require&channelBinding=require`. Usuário e senha vão em variáveis separadas.
- O Flyway cria o schema (V1–V12) e o `SementeAdmin` cria o admin na primeira subida com o banco vazio.

## Render (API)

New → Web Service, a partir do repositório GitHub:

| Campo | Valor |
|---|---|
| Root Directory | `backend` |
| Runtime / Language | Docker (usa `backend/Dockerfile`) |
| Branch | `main` |
| Region | Ohio (US East), a mesma do Neon |
| Instance Type | Free |
| Health Check Path | `/api/saude` |

Variáveis de ambiente:

| Variável | Valor |
|---|---|
| `DATABASE_URL` | JDBC do Neon (acima) |
| `DATABASE_USERNAME` | `neondb_owner` |
| `DATABASE_PASSWORD` | senha do Neon (segredo) |
| `JWT_SEGREDO` | ≥ 32 caracteres aleatórios (segredo) |
| `ADMIN_EMAIL` | e-mail do admin |
| `ADMIN_PASSWORD` | senha do admin (segredo; só é usada se o banco não tiver admin) |
| `FRONTEND_ORIGIN` | `https://<projeto>.vercel.app` |
| `GEMINI_API_KEY` | opcional; vazio desliga o assistente |

O Dockerfile já define `SPRING_PROFILES_ACTIVE=prod` e limita a JVM para os 512 MB do plano free. O Render injeta `PORT`, que o perfil `prod` lê.

## Vercel (frontend)

Add New → Project, mesmo repositório:

| Campo | Valor |
|---|---|
| Root Directory | `frontend` |
| Framework | Next.js |
| `API_URL` | `https://<servico>.onrender.com` |

O rewrite é resolvido no build. Se a URL do Render mudar, faça redeploy na Vercel.

## Keep-alive (GitHub Actions)

- O workflow `.github/workflows/keep-alive.yml` faz `GET https://paulo-personal-api.onrender.com/api/saude` a cada 10 minutos. O repositório é público, então os minutos do Actions são gratuitos.
- O GitHub pode atrasar execuções agendadas e desativa o agendamento após 60 dias sem atividade no repositório; nesse caso, reative em Actions → keep-alive.
- O endpoint não acessa o banco, então o Neon continua hibernando quando ninguém usa o site.
- Um serviço sempre acordado consome ~744 das 750 h/mês free do workspace do Render. Não coloque outro Web Service free no mesmo workspace; Static Sites não consomem horas.

## Perfis

| Perfil | Banco | Uso |
|---|---|---|
| `dev` (padrão) | o do `.env` (hoje, o Neon) | rodar localmente |
| `prod` | variáveis de ambiente | Render |
| `test` | H2 | testes automatizados (o `pom.xml` força este perfil) e dados fictícios locais com `SPRING_PROFILES_ACTIVE=test` |

Atenção: com o `.env` apontando para o Neon, o ambiente local e o site publicado usam **o mesmo banco**.

## Limites dos planos gratuitos

- **Vercel Hobby:** proxy externo de até 120 s (o assistente Gemini leva até 90 s). O plano é para uso não comercial.
- **Render free:** 0,1 CPU e 512 MB. Pode reiniciar a qualquer momento; os limites de tentativa de login, mantidos em memória, zeram nesses reinícios.
- **Neon free:** ~100 CU-h/mês e 1 GB. Hiberna após 5 min sem uso; a primeira consulta depois disso leva ~1 s.
