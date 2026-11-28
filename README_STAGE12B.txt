Stage 12B: extract into project root AFTER Stage 12A. Stop running app first.
Run .\mvnw.cmd clean test then .\mvnw.cmd spring-boot:run.
On a saved trip click Cover photo, choose JPEG/PNG <=2MB, then Save photo. View photo opens zoom dialog. Profile photo works similarly.
Photo operations save independently of other profile fields. No public uploads directory mapping. Images are delivered inline to authenticated views; small-project design, not optimized for many images.
If 1MB+ uploads fail, check spring.servlet.multipart.max-file-size=2MB and max-request-size=3MB.
Do not commit uploads/ or .env.
