import "@fontsource-variable/dm-sans/index.css";
import "@fontsource/fraunces/latin-900-italic.css";
import "./style.css";

export const metadata = {
  title: "IndieWave · Radio y catálogo",
  description: "Una señal independiente en crema y granate.",
};

export default function Layout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="es">
      <body>{children}</body>
    </html>
  );
}
