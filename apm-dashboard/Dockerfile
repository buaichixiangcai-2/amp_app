# ============================================
# 前端多阶段构建：Node 编译 → Nginx 部署
# ============================================

# 阶段一：Node 编译前端
FROM node:18-alpine AS frontend-build
WORKDIR /build
COPY package.json package-lock.json* ./
RUN npm install --registry https://registry.npmmirror.com
COPY . .
RUN npm run build

# 阶段二：Nginx 部署
FROM nginx:alpine
# 删除默认配置
RUN rm /etc/nginx/conf.d/default.conf
COPY --from=frontend-build /build/dist /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
