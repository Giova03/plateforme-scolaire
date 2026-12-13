# ---------- Etape 1 : construction du bundle ----------
FROM node:22-alpine AS construction
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npx ng build --configuration production

# ---------- Etape 2 : service statique durcie ----------
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=construction /app/dist/scolaria-frontend/browser /usr/share/nginx/html

# Utilisateur non root (image nginx : /var/cache et /var/run sont des volumes du compose)
RUN chown -R 101:101 /usr/share/nginx/html

EXPOSE 8081
HEALTHCHECK --interval=30s --timeout=5s CMD wget -qO- http://127.0.0.1:8081/ >/dev/null || exit 1
