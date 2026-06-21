FROM node:20-alpine AS build

WORKDIR /app

COPY animal-platform-frontend/package*.json ./
RUN npm ci

COPY animal-platform-frontend/ ./

RUN npm run build -- --configuration production

FROM nginx:1.27-alpine

COPY deploy/nginx/default.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/animal-platform-frontend/browser /usr/share/nginx/html

EXPOSE 80
