FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
COPY tsconfig.base.json ./
COPY packages/shared/package.json packages/shared/
RUN npm ci
COPY packages/shared packages/shared
COPY . .
# NEXT_PUBLIC_* values are inlined at build time, so they must be build args, not runtime env.
ARG NEXT_PUBLIC_SOCIAL_ENABLED=false
ENV NEXT_PUBLIC_SOCIAL_ENABLED=$NEXT_PUBLIC_SOCIAL_ENABLED
ARG NEXT_PUBLIC_MARKET_STREAM_URL=
ENV NEXT_PUBLIC_MARKET_STREAM_URL=$NEXT_PUBLIC_MARKET_STREAM_URL
RUN npm run build:shared && npm run build

FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production
COPY package.json package-lock.json ./
COPY packages/shared/package.json packages/shared/
RUN npm ci --omit=dev
COPY --from=build /app/.next .next
COPY --from=build /app/public public
# next start reads images.remotePatterns and other settings from here at runtime.
COPY next.config.ts ./
COPY --from=build /app/packages/shared/dist packages/shared/dist
EXPOSE 3000
CMD ["npm", "run", "start"]
