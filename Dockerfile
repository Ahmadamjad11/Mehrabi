FROM node:22.13.0-bookworm-slim

WORKDIR /app

RUN npm install --global pnpm@9.12.0 && test "$(pnpm --version)" = "9.12.0"

COPY package.json pnpm-lock.yaml .npmrc pnpm-workspace.yaml ./
RUN pnpm install --frozen-lockfile
COPY . .
RUN pnpm build

ENV NODE_ENV=production
EXPOSE 3000
RUN chown -R node:node /app
USER node
CMD ["pnpm", "start"]
