package com.example.data.templates

import com.example.R
import com.example.data.model.DeployStep

object BackendCodeTemplates {

    val deploySteps: List<DeployStep> = listOf(
        DeployStep(
            id = "step_b",
            code = "B",
            titleRes = R.string.step_b_title,
            descRes = R.string.step_b_desc,
            commandHint = "docker build -t go-items-api .",
            badge = "Docker"
        ),
        DeployStep(
            id = "step_b1",
            code = "B1",
            titleRes = R.string.step_b1_title,
            descRes = R.string.step_b1_desc,
            commandHint = "Deploy Docker Image → Auto HTTPS",
            badge = "Render / Fly / Railway"
        ),
        DeployStep(
            id = "step_c",
            code = "C",
            titleRes = R.string.step_c_title,
            descRes = R.string.step_c_desc,
            commandHint = "GET /items • POST /items • DELETE /items/{id}",
            badge = "REST API"
        ),
        DeployStep(
            id = "step_c1",
            code = "C1",
            titleRes = R.string.step_c1_title,
            descRes = R.string.step_c1_desc,
            commandHint = "https://your-domain.com/items",
            badge = "HTTPS URL"
        ),
        DeployStep(
            id = "step_d",
            code = "D",
            titleRes = R.string.step_d_title,
            descRes = R.string.step_d_desc,
            commandHint = "Android APK → Install & Sync",
            badge = "Mobile Deploy"
        )
    )

    val goServerCode: String = """
package main

import (
    "encoding/json"
    "fmt"
    "log"
    "net/http"
    "os"
    "strings"
    "sync"
    "time"
)

type Item struct {
    ID          string `json:"id"`
    Name        string `json:"name"`
    Description string `json:"description,omitempty"`
    CreatedAt   string `json:"created_at"`
}

var (
    mu     sync.RWMutex
    items  = []Item{}
    nextID = 1
)

func enableCORS(w http.ResponseWriter) {
    w.Header().Set("Content-Type", "application/json")
    w.Header().Set("Access-Control-Allow-Origin", "*")
    w.Header().Set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS")
    w.Header().Set("Access-Control-Allow-Headers", "Content-Type, Authorization")
}

func itemsHandler(w http.ResponseWriter, r *http.Request) {
    enableCORS(w)
    if r.Method == http.MethodOptions {
        w.WriteHeader(http.StatusNoContent)
        return
    }
    switch r.Method {
    case http.MethodGet:
        mu.RLock()
        defer mu.RUnlock()
        json.NewEncoder(w).Encode(items)
    case http.MethodPost:
        var body struct {
            Name        string `json:"name"`
            Description string `json:"description"`
        }
        if err := json.NewDecoder(r.Body).Decode(&body); err != nil || strings.TrimSpace(body.Name) == "" {
            http.Error(w, `{"error":"name is required"}`, http.StatusBadRequest)
            return
        }
        mu.Lock()
        item := Item{
            ID:          fmt.Sprintf("%d", nextID),
            Name:        strings.TrimSpace(body.Name),
            Description: strings.TrimSpace(body.Description),
            CreatedAt:   time.Now().UTC().Format(time.RFC3339),
        }
        nextID++
        items = append([]Item{item}, items...)
        mu.Unlock()
        w.WriteHeader(http.StatusCreated)
        json.NewEncoder(w).Encode(item)
    default:
        http.Error(w, `{"error":"method not allowed"}`, http.StatusMethodNotAllowed)
    }
}

func itemByIDHandler(w http.ResponseWriter, r *http.Request) {
    enableCORS(w)
    if r.Method == http.MethodOptions {
        w.WriteHeader(http.StatusNoContent)
        return
    }
    if r.Method != http.MethodDelete {
        http.Error(w, `{"error":"method not allowed"}`, http.StatusMethodNotAllowed)
        return
    }
    id := strings.TrimPrefix(r.URL.Path, "/items/")
    mu.Lock()
    defer mu.Unlock()
    for i, it := range items {
        if it.ID == id {
            items = append(items[:i], items[i+1:]...)
            w.WriteHeader(http.StatusOK)
            json.NewEncoder(w).Encode(map[string]string{"deleted": id})
            return
        }
    }
    http.Error(w, `{"error":"item not found"}`, http.StatusNotFound)
}

func main() {
    port := os.Getenv("PORT")
    if port == "" {
        port = "8080"
    }
    http.HandleFunc("/items", itemsHandler)
    http.HandleFunc("/items/", itemByIDHandler)
    log.Printf("Go API listening on :%s", port)
    log.Fatal(http.ListenAndServe(":"+port, nil))
}
    """.trimIndent()

    val dockerfileCode: String = """
# Stage 1: Build Go binary
FROM golang:1.23-alpine AS builder
WORKDIR /app
COPY main.go ./
RUN go mod init go-items-api && CGO_ENABLED=0 GOOS=linux go build -o server main.go

# Stage 2: Minimal HTTPS-ready runtime for Render / Fly.io / Railway
FROM alpine:3.20
WORKDIR /app
COPY --from=builder /app/server .
ENV PORT=8080
EXPOSE 8080
CMD ["./server"]
    """.trimIndent()

    fun buildCurlCommands(baseUrl: String, itemsPath: String): String {
        val url = if (baseUrl.isBlank()) {
            "https://your-app.onrender.com$itemsPath"
        } else {
            "${baseUrl.trimEnd('/')}$itemsPath"
        }
        return """
# 1. GET — Fetch all items
curl -sS "$url"

# 2. POST — Create a new item
curl -sS -X POST "$url" \
  -H "Content-Type: application/json" \
  -d '{"name":"Docker Deploy","description":"HTTPS live on cloud"}'

# 3. DELETE — Remove an item (ID = 1)
curl -sS -X DELETE "$url/1"
        """.trimIndent()
    }
}
