# Sitio estático: no necesita compilarse, nginx sirve los archivos tal cual.
FROM nginx:1.27-alpine

COPY docker/nginx.conf /etc/nginx/conf.d/default.conf

# Solo los archivos del sitio (sin el Dockerfile ni la configuración de nginx)
WORKDIR /usr/share/nginx/html
COPY index.html 404.html sw.js manifest.webmanifest favicon.ico ./
COPY pages ./pages
COPY js ./js
COPY css ./css
COPY assets ./assets

EXPOSE 80
