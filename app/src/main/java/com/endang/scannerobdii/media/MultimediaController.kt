package com.endang.scannerobdii.media

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import java.net.URLEncoder

class MultimediaController(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    var currentTrackUri: String? = null
        private set
    var currentTrackTitle: String = "Belum ada lagu dipilih"
        private set
    var isPlaying: Boolean = false
        private set

    fun playAudioUri(uriString: String, title: String): Boolean {
        return try {
            stopAudio()
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                prepare()
                start()
                setOnCompletionListener {
                    this@MultimediaController.isPlaying = false
                }
            }
            mediaPlayer = mp
            currentTrackUri = uriString
            currentTrackTitle = title
            isPlaying = true
            true
        } catch (_: Exception) {
            isPlaying = false
            false
        }
    }

    fun togglePlayPause(): Boolean {
        val mp = mediaPlayer ?: return false
        return try {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                mp.start()
                isPlaying = true
            }
            isPlaying
        } catch (_: Exception) {
            false
        }
    }

    fun stopAudio() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        isPlaying = false
    }

    fun buildYouTubeUrl(queryOrInput: String): String {
        val trimmed = queryOrInput.trim()
        if (trimmed.isEmpty()) return "https://m.youtube.com"
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return "https://m.youtube.com/results?search_query=$encoded"
    }

    fun buildGoogleMapsUrl(destinationOrQuery: String): String {
        val trimmed = destinationOrQuery.trim()
        if (trimmed.isEmpty()) {
            return "https://www.openstreetmap.org/?mlat=-6.1783&mlon=106.6319#map=12/-6.1783/106.6319"
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return "https://www.openstreetmap.org/search?query=$encoded"
    }

    fun buildEmbeddedMapHtml(destinationOrQuery: String, reloadNonce: Int): String {
        val safeQuery = destinationOrQuery.trim().ifEmpty { "Tangerang" }
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("'", "\\'")
            .replace("<", "&lt;")

        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
              <style>
                html, body {
                  width: 100%;
                  height: 100%;
                  margin: 0;
                  padding: 0;
                  background: #0d1b2a;
                  color: #ffffff;
                  font-family: sans-serif;
                  overflow: hidden;
                }
                #mapWrap {
                  position: relative;
                  width: 100%;
                  height: 100%;
                  background: #132238;
                }
                #map {
                  width: 100%;
                  height: 100%;
                  position: relative;
                  z-index: 2;
                }
                #gridFallback {
                  position: absolute;
                  inset: 0;
                  z-index: 1;
                  background-image:
                    linear-gradient(to right, rgba(0,229,255,0.08) 1px, transparent 1px),
                    linear-gradient(to bottom, rgba(0,229,255,0.08) 1px, transparent 1px);
                  background-size: 32px 32px;
                  display: flex;
                  flex-direction: column;
                  align-items: center;
                  justify-content: center;
                  text-align: center;
                  padding: 16px;
                }
                .hud {
                  position: fixed;
                  top: 8px;
                  left: 8px;
                  right: 8px;
                  z-index: 9999;
                  background: rgba(13, 27, 42, 0.92);
                  border: 1px solid #00e5ff;
                  border-radius: 8px;
                  padding: 6px 10px;
                  font-size: 12px;
                }
                .controls {
                  position: fixed;
                  bottom: 10px;
                  right: 10px;
                  z-index: 9999;
                  display: flex;
                  gap: 6px;
                }
                .btn {
                  background: #0d1b2a;
                  color: #00e5ff;
                  border: 1px solid #00e5ff;
                  border-radius: 6px;
                  padding: 6px 10px;
                  font-size: 13px;
                  font-weight: bold;
                }
              </style>
            </head>
            <body data-nonce="$reloadNonce">
              <div id="mapWrap">
                <div id="gridFallback">
                  <div style="font-size:15px;font-weight:bold;color:#00e5ff;">Peta In-App EndangScannerOBDII</div>
                  <div id="coordInfo" style="font-size:12px;color:#76ff03;margin-top:4px;">Koordinat: -6.1783, 106.6319</div>
                  <div style="font-size:11px;color:#b0bec5;margin-top:4px;">Geser / zoom peta atau cari tujuan di kolom atas</div>
                </div>
                <div id="map"></div>
              </div>
              <div id="hud" class="hud">Memuat peta: $safeQuery</div>
              <div class="controls">
                <button class="btn" onclick="zoomStep(1)">+</button>
                <button class="btn" onclick="zoomStep(-1)">-</button>
                <button class="btn" onclick="centerUser()">GPS</button>
              </div>
              <script>
                var lat = -6.1783;
                var lon = 106.6319;
                var zoom = 14;
                var labelText = "$safeQuery";
                var leafletReady = false;
                var lMap = null;
                var lMarker = null;
                var userLat = null;
                var userLon = null;

                function updateCoordInfo() {
                  var el = document.getElementById("coordInfo");
                  if (el) {
                    el.innerText = labelText + " (" + lat.toFixed(4) + ", " + lon.toFixed(4) + " | z" + zoom + ")";
                  }
                }

                function zoomStep(delta) {
                  zoom = Math.max(3, Math.min(18, zoom + delta));
                  if (leafletReady && lMap) {
                    lMap.setZoom(zoom);
                  }
                  updateCoordInfo();
                }

                function centerUser() {
                  if (userLat !== null && userLon !== null) {
                    lat = userLat;
                    lon = userLon;
                    zoom = 16;
                    labelText = "Posisi GPS Anda";
                    if (leafletReady && lMap && lMarker) {
                      lMap.setView([lat, lon], zoom);
                      lMarker.setLatLng([lat, lon]).bindPopup(labelText).openPopup();
                    }
                    document.getElementById("hud").innerText = "Terpusat ke GPS Anda";
                    updateCoordInfo();
                  } else {
                    requestGps();
                  }
                }

                function initLeaflet() {
                  if (typeof L === "undefined") {
                    document.getElementById("hud").innerText = "Peta grid aktif untuk: " + labelText;
                    updateCoordInfo();
                    return;
                  }
                  try {
                    lMap = L.map("map", { zoomControl: false }).setView([lat, lon], zoom);
                    var osmLayer = L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
                      maxZoom: 19,
                      attribution: "&copy; OpenStreetMap"
                    });
                    var cartoLayer = L.tileLayer("https://basemaps.cartocdn.com/light_all/{z}/{x}/{y}.png", {
                      maxZoom: 19,
                      attribution: "&copy; Carto"
                    });
                    osmLayer.on("tileerror", function() {
                      if (!lMap.hasLayer(cartoLayer)) {
                        cartoLayer.addTo(lMap);
                      }
                    });
                    osmLayer.addTo(lMap);

                    lMarker = L.marker([lat, lon]).addTo(lMap);
                    lMarker.bindPopup(labelText).openPopup();
                    lMap.on("moveend", function() {
                      var c = lMap.getCenter();
                      lat = c.lat;
                      lon = c.lng;
                      zoom = lMap.getZoom();
                      updateCoordInfo();
                    });
                    leafletReady = true;
                    document.getElementById("hud").innerText = "Peta aktif: " + labelText;
                  } catch (e) {
                    document.getElementById("hud").innerText = "Mode peta aktif: " + labelText;
                  }
                  updateCoordInfo();
                }

                function searchLocation(query) {
                  if (!query) return;
                  var url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=" + encodeURIComponent(query);
                  fetch(url)
                    .then(function(r) { return r.json(); })
                    .then(function(data) {
                      if (data && data.length > 0) {
                        lat = parseFloat(data[0].lat);
                        lon = parseFloat(data[0].lon);
                        zoom = 15;
                        labelText = data[0].display_name.split(",")[0];
                        if (leafletReady && lMap && lMarker) {
                          lMap.setView([lat, lon], zoom);
                          lMarker.setLatLng([lat, lon]).bindPopup(data[0].display_name).openPopup();
                        }
                        document.getElementById("hud").innerText = "Lokasi: " + data[0].display_name;
                      } else {
                        document.getElementById("hud").innerText = "Peta: " + query + " (lokasi belum spesifik)";
                      }
                      updateCoordInfo();
                    })
                    .catch(function() {
                      document.getElementById("hud").innerText = "Peta: " + query;
                      updateCoordInfo();
                    });
                }

                function requestGps() {
                  if (navigator.geolocation) {
                    navigator.geolocation.getCurrentPosition(function(pos) {
                      userLat = pos.coords.latitude;
                      userLon = pos.coords.longitude;
                      lat = userLat;
                      lon = userLon;
                      if (leafletReady && lMap) {
                        L.circleMarker([userLat, userLon], {
                          radius: 7,
                          color: "#76ff03",
                          fillColor: "#76ff03",
                          fillOpacity: 0.9
                        }).addTo(lMap).bindPopup("Posisi Anda");
                        if (!labelText || labelText === "Tangerang" || labelText === "SPBU terdekat") {
                          lMap.setView([userLat, userLon], 15);
                          if (lMarker) lMarker.setLatLng([userLat, userLon]);
                        }
                      }
                      updateCoordInfo();
                    }, function() {});
                  }
                }

                var cssLink = document.createElement("link");
                cssLink.rel = "stylesheet";
                cssLink.href = "https://unpkg.com/leaflet@1.9.4/dist/leaflet.css";
                document.head.appendChild(cssLink);

                var scriptEl = document.createElement("script");
                scriptEl.src = "https://unpkg.com/leaflet@1.9.4/dist/leaflet.js";
                scriptEl.onload = function() {
                  initLeaflet();
                  searchLocation(labelText);
                  requestGps();
                };
                scriptEl.onerror = function() {
                  initLeaflet();
                  searchLocation(labelText);
                  requestGps();
                };
                document.head.appendChild(scriptEl);
                setTimeout(function() {
                  if (!leafletReady) {
                    initLeaflet();
                    searchLocation(labelText);
                  }
                }, 1500);
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    fun handleSpecialScheme(rawUrl: String): Boolean {
        val lower = rawUrl.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return false
        }
        return try {
            if (lower.startsWith("intent://")) {
                val parsed = Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME)
                val fallbackUrl = parsed.getStringExtra("browser_fallback_url")
                if (!fallbackUrl.isNullOrBlank()) {
                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(webIntent)
                    return true
                }
                parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(parsed)
                true
            } else {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }
        } catch (_: Exception) {
            true
        }
    }

    fun launchExternalMapsNavigation(destinationOrQuery: String): String {
        val trimmed = destinationOrQuery.trim()
        val navUri = if (trimmed.isEmpty()) {
            Uri.parse("https://maps.google.com/?q=Indonesia")
        } else {
            Uri.parse("google.navigation:q=${Uri.encode(trimmed)}")
        }
        val primaryIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(primaryIntent)
            "Membuka aplikasi navigasi untuk: ${if (trimmed.isEmpty()) "Peta" else trimmed}"
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsUrl(trimmed))).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
                "Membuka peta di browser untuk: ${if (trimmed.isEmpty()) "Peta" else trimmed}"
            } catch (_: Exception) {
                "Gagal membuka aplikasi peta eksternal. Gunakan peta bawaan di bawah."
            }
        }
    }
}
