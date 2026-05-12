FROM node:20-alpine AS frontend-build

WORKDIR /frontend

COPY quiz-frontend/package.json ./
COPY quiz-frontend/package-lock.json ./
RUN npm ci

COPY quiz-frontend/ ./

ARG VITE_API_BASE_URL=/
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}

RUN npm run build

FROM nginx:1.27-alpine

COPY nginx/conf.d/default.conf /etc/nginx/conf.d/default.conf
COPY --from=frontend-build /frontend/dist /usr/share/nginx/html

EXPOSE 80
