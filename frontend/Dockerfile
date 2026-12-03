# ---- Etapa 1: compilar con Node ----
FROM node:22-alpine AS build
WORKDIR /app
# Primero solo package*.json: si no cambian, Docker reutiliza el npm ci anterior
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# La URL del gateway queda "horneada" en el JS al compilar (Vite la lee de import.meta.env)
ARG VITE_API_URL=http://localhost:8080
ENV VITE_API_URL=$VITE_API_URL
RUN npm run build

# ---- Etapa 2: servir los archivos estáticos ----
FROM nginxinc/nginx-unprivileged:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html