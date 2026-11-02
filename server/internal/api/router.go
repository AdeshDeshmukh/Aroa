package api

import (
	"encoding/json"
	"net/http"
	"sync"
	"time"
)

type SyncBlob struct {
	ID        string    `json:"id"`
	DeviceID  string    `json:"device_id"`
	Payload   string    `json:"payload"` // Base64 encoded AES-256-GCM ciphertext
	Version   int64     `json:"version"`
	UpdatedAt time.Time `json:"updated_at"`
}

type ServerState struct {
	mu      sync.RWMutex
	devices map[string]string   // deviceID -> publicKey
	blobs   map[string]SyncBlob // deviceID -> latest encrypted blob
}

func NewServerState() *ServerState {
	return &ServerState{
		devices: make(map[string]string),
		blobs:   make(map[string]SyncBlob),
	}
}

func SetupRouter(state *ServerState) http.Handler {
	mux := http.NewServeMux()

	// Health check
	mux.HandleFunc("GET /api/v1/health", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		json.NewEncoder(w).Encode(map[string]any{
			"status":  "ok",
			"service": "aroa-sync-server",
			"version": "1.0.0",
		})
	})

	// Device registration
	mux.HandleFunc("POST /api/v1/device/register", func(w http.ResponseWriter, r *http.Request) {
		var req struct {
			DeviceID  string `json:"device_id"`
			PublicKey string `json:"public_key"`
		}
		if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
			http.Error(w, "invalid request body", http.StatusBadRequest)
			return
		}

		state.mu.Lock()
		state.devices[req.DeviceID] = req.PublicKey
		state.mu.Unlock()

		w.Header().Set("Content-Type", "application/json")
		w.WriteHeader(http.StatusCreated)
		json.NewEncoder(w).Encode(map[string]string{
			"status": "registered",
			"device": req.DeviceID,
		})
	})

	// Push encrypted sync blob
	mux.HandleFunc("POST /api/v1/sync/push", func(w http.ResponseWriter, r *http.Request) {
		var blob SyncBlob
		if err := json.NewDecoder(r.Body).Decode(&blob); err != nil {
			http.Error(w, "invalid payload", http.StatusBadRequest)
			return
		}

		blob.UpdatedAt = time.Now().UTC()

		state.mu.Lock()
		state.blobs[blob.DeviceID] = blob
		state.mu.Unlock()

		w.Header().Set("Content-Type", "application/json")
		json.NewEncoder(w).Encode(map[string]any{
			"status":  "synced",
			"version": blob.Version,
		})
	})

	// Pull encrypted sync blob
	mux.HandleFunc("GET /api/v1/sync/pull", func(w http.ResponseWriter, r *http.Request) {
		deviceID := r.URL.Query().Get("device_id")
		if deviceID == "" {
			http.Error(w, "missing device_id", http.StatusBadRequest)
			return
		}

		state.mu.RLock()
		blob, found := state.blobs[deviceID]
		state.mu.RUnlock()

		if !found {
			http.Error(w, "no sync blob found", http.StatusNotFound)
			return
		}

		w.Header().Set("Content-Type", "application/json")
		json.NewEncoder(w).Encode(blob)
	})

	return mux
}

