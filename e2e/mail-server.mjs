// Stand-in for the Resend API: stores what would have been sent so tests can follow the links.
import http from "node:http";

const sent = [];
http.createServer((request, response) => {
  let body = "";
  request.on("data", (chunk) => { body += chunk; });
  request.on("end", () => {
    if (request.method === "POST") sent.push(JSON.parse(body));
    response.writeHead(200, { "Content-Type": "application/json" });
    response.end(request.method === "POST" ? '{"id":"test"}' : JSON.stringify(sent));
  });
}).listen(8025, "127.0.0.1");
