package api

import (
	"bytes"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestHealthEndpoint(t *testing.T) {
	state := NewServerState()
	router := SetupRouter(state)

	req := httptest.NewRequest(http.MethodGet, "/api/v1/health", nil)
	w := httptest.NewRecorder()

	router.ServeHTTP(w, req)

	if w.Code != http.StatusOK {
		t.Fatalf("expected status 200, got %d", w.Code)
	}

	var res map[string]any
	if err := json.Unmarshal(w.Body.Bytes(), &res); err != nil {
		t.Fatalf("invalid json response: %v", err)
	}

	if res["status"] != "ok" {
		t.Errorf("expected status ok, got %v", res["status"])
	}
}

func TestDeviceRegistrationAndSyncBlobRoundtrip(t *testing.T) {
	state := NewServerState()
	router := SetupRouter(state)

	// 1. Register device
	regPayload := []byte(`{"device_id":"dev-123","public_key":"base64pubkey"}`)
	regReq := httptest.NewRequest(http.MethodPost, "/api/v1/device/register", bytes.NewBuffer(regPayload))
	regRecorder := httptest.NewRecorder()
	router.ServeHTTP(regRecorder, regReq)

	if regRecorder.Code != http.StatusCreated {
		t.Fatalf("expected 201 Created, got %d", regRecorder.Code)
	}

	// 2. Push encrypted blob
	syncPayload := []byte(`{"device_id":"dev-123","payload":"encrypted_aes_ciphertext","version":1}`)
	syncReq := httptest.NewRequest(http.MethodPost, "/api/v1/sync/push", bytes.NewBuffer(syncPayload))
	syncRecorder := httptest.NewRecorder()
	router.ServeHTTP(syncRecorder, syncReq)

	if syncRecorder.Code != http.StatusOK {
		t.Fatalf("expected 200 OK on sync push, got %d", syncRecorder.Code)
	}

	// 3. Pull encrypted blob
	pullReq := httptest.NewRequest(http.MethodGet, "/api/v1/sync/pull?device_id=dev-123", nil)
	pullRecorder := httptest.NewRecorder()
	router.ServeHTTP(pullRecorder, pullReq)

	if pullRecorder.Code != http.StatusOK {
		t.Fatalf("expected 200 OK on sync pull, got %d", pullRecorder.Code)
	}

	var fetchedBlob SyncBlob
	if err := json.Unmarshal(pullRecorder.Body.Bytes(), &fetchedBlob); err != nil {
		t.Fatalf("failed to decode sync blob: %v", err)
	}

	if fetchedBlob.Payload != "encrypted_aes_ciphertext" {
		t.Errorf("expected encrypted payload, got %s", fetchedBlob.Payload)
	}
	if fetchedBlob.Version != 1 {
		t.Errorf("expected version 1, got %d", fetchedBlob.Version)
	}
}

