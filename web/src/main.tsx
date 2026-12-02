
  import { createRoot } from "react-dom/client";
  import App from "./App.tsx";
  import { AppErrorBoundary } from "./components/AppErrorBoundary";
  import { initializeApiBaseUrl } from "./lib/api";
  import "./index.css";

  async function bootstrap() {
    await initializeApiBaseUrl();
    createRoot(document.getElementById("root")!).render(
      <AppErrorBoundary><App /></AppErrorBoundary>
    );
  }

  void bootstrap();
  
