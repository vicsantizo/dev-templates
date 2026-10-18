# syntax=docker/dockerfile:1
# Base images are pinned by digest; Renovate proposes updates.

# --- dev: the Vite dev server with HMR, used by docker-compose.yml (source is bind-mounted, not copied)
FROM node:24.21.0-alpine@sha256:ebfe2f90462722a7a4de65e91990e97fe0d401c70e0e762c5b53302f905ec1c1 AS dev
# pnpm 12 ships as a native binary that Node 24's bundled Corepack can't start, so install it explicitly.
RUN npm install --global pnpm@12.12.0
WORKDIR /app
EXPOSE 5173
CMD ["sh", "-c", "pnpm install --frozen-lockfile && pnpm dev --host 0.0.0.0"]

# --- build: production bundle
FROM dev AS build
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
RUN pnpm install --frozen-lockfile
COPY . .
# Vite bakes this into the bundle at build time: build one image per environment.
ARG VITE_API_URL
ENV VITE_API_URL=${VITE_API_URL}
RUN pnpm build

# --- production: static files served by nginx (default target)
FROM nginx:1.29-alpine@sha256:5616878291a2eed594aee8db4dade5878cf7edcb475e59193904b198d9b830de
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
