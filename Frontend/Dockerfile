# 1. fabriquer le site avec Node    2. garder seulement les fichiers, servis par nginx
FROM node:24-alpine AS fabrication
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npx ng build

FROM nginx:1.29-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=fabrication /app/dist/Frontend/browser /usr/share/nginx/html
