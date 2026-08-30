# ==============================================================================
# Stage 1: Build React SPA production bundle with Node 20
# ==============================================================================
FROM node:20-alpine AS builder
WORKDIR /app

# Install project dependencies
COPY package.json package-lock.json ./
RUN npm ci

# Copy frontend source code and run production build
COPY . .
RUN npm run build

# ==============================================================================
# Stage 2: Production Nginx web server
# ==============================================================================
FROM nginx:1.27-alpine AS runtime

# Copy custom Nginx virtual host configuration
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copy compiled static assets from builder stage
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
