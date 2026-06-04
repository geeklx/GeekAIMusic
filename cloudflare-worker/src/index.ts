export interface Env {
  GEEK_MUSIC_KV: KVNamespace;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    const path = url.pathname;

    // Standard headers for API responses with CORS enabled
    const headers = {
      "Content-Type": "application/json",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization"
    };

    // Handle preflight OPTIONS requests
    if (request.method === "OPTIONS") {
      return new Response(null, { headers });
    }

    try {
      // 1. GET /api/songs - Fetch synced online songs
      if (path === "/api/songs" && request.method === "GET") {
        const songs = await env.GEEK_MUSIC_KV.get("online_songs") || JSON.stringify([
          {
            id: "online_1",
            title: "Cybernetic Rain",
            artist: "GeekAI Ensemble",
            album: "The Digital Cloud",
            duration: 185000,
            lyrics: "[00:00] Synth intro playing...\n[00:15] Code flows in the silent room\n[00:30] Like neon light pierce through the gloom\n[00:45] Cloudflare sync keeps the mind awake\n[01:05] Every digital step we take",
            audioUrl: "https://geekaiapp.top/assets/cyber_rain.mp3",
            category: "Cyberpunk"
          },
          {
            id: "online_2",
            title: "Worker Threads",
            artist: "Lofi Edge",
            album: "Edge Cache Vibes",
            duration: 210000,
            lyrics: "[00:00] Soft acoustic guitar intro...\n[00:20] Serving pages in 1ms\n[00:40] Non-blocking loops never press\n[01:00] Cloud KV stores data tight\n[01:20] Syncing safely through the night",
            audioUrl: "https://geekaiapp.top/assets/worker_threads.mp3",
            category: "Lofi"
          }
        ]);
        return new Response(songs, { headers, status: 200 });
      }

      // 2. POST /api/songs - Sync fresh lists to Cloudflare KV
      if (path === "/api/songs" && request.method === "POST") {
        const body = await request.text();
        // Verify JSON validity
        JSON.parse(body);
        await env.GEEK_MUSIC_KV.put("online_songs", body);
        return new Response(JSON.stringify({ success: true, message: "Songs synced to Cloudflare KV!" }), { headers, status: 200 });
      }

      // 3. GET /api/comments - Fetch community forum
      if (path === "/api/comments" && request.method === "GET") {
        const comments = await env.GEEK_MUSIC_KV.get("community_comments") || JSON.stringify([
          {
            id: 1,
            songId: "online_1",
            songTitle: "Cybernetic Rain",
            artist: "GeekAI Ensemble",
            username: "CloudflareWizard",
            content: "Wow! The latency of Cloudflare Worker is super thin! Absolute jam!",
            timestamp: Date.now() - 3600000,
            likes: 42
          },
          {
            id: 2,
            songId: "online_2",
            songTitle: "Worker Threads",
            artist: "Lofi Edge",
            username: "KotlinCoder",
            content: "Perfect background study music while coding in Jetpack Compose.",
            timestamp: Date.now() - 7200000,
            likes: 18
          }
        ]);
        return new Response(comments, { headers, status: 200 });
      }

      // 4. POST /api/comments - Create a post
      if (path === "/api/comments" && request.method === "POST") {
        const body = await request.text();
        const newComment = JSON.parse(body);
        
        const existingCommentsString = await env.GEEK_MUSIC_KV.get("community_comments") || "[]";
        const comments = JSON.parse(existingCommentsString);
        
        newComment.id = comments.length + 1;
        newComment.timestamp = Date.now();
        comments.unshift(newComment); // Add to beginning
        
        await env.GEEK_MUSIC_KV.put("community_comments", JSON.stringify(comments));
        return new Response(JSON.stringify({ success: true, comment: newComment }), { headers, status: 200 });
      }

      // 5. GET /api/stats - Listening statistics
      if (path === "/api/stats" && request.method === "GET") {
        const stats = await env.GEEK_MUSIC_KV.get("listening_stats") || JSON.stringify({
          totalPlayCount: 256,
          totalListeningMinutes: 1040,
          favoriteCategory: "Synthwave",
          dailyProgress: [12, 18, 5, 24, 30, 15, 8] // Last 7 days counts
        });
        return new Response(stats, { headers, status: 200 });
      }

      // Default routing
      return new Response(JSON.stringify({ error: "Endpoint not found" }), { headers, status: 404 });
    } catch (e: any) {
      return new Response(JSON.stringify({ error: e.message || "Internal server error" }), {
        headers,
        status: 500
      });
    }
  }
};
