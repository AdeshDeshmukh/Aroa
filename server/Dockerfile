# Stage 1: Build the Go binary
FROM golang:1.22-alpine AS builder

WORKDIR /app
COPY go.mod ./
COPY . .

RUN CGO_ENABLED=0 GOOS=linux go build -ldflags="-w -s" -o aroa-server ./cmd/aroa-server

# Stage 2: Minimal scratch / distroless runtime
FROM alpine:3.20

WORKDIR /app
COPY --from=builder /app/aroa-server /app/aroa-server

EXPOSE 8080
ENV PORT=8080

USER 10001:10001

ENTRYPOINT ["/app/aroa-server"]

