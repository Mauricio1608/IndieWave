const backend = process.env.API_ORIGIN ?? "http://127.0.0.1:8080";
export default {
  devIndicators: false,
  experimental: { proxyClientMaxBodySize: "18mb" },
  async rewrites() {
    return [{ source: "/api/:path*", destination: backend + "/api/:path*" }];
  },
};
