# Teximg
AI text-to-image app: Java 21, Spring Boot, MongoDB Atlas, React, ClipDrop API, Razorpay (test mode).

Features: JWT login, credits, image generation, background removal, light/luminance/texture editing, history, payments.

## Run
1. `server/.env`: fill the values listed in `server/.env.example`
2. `cd server` then `.\mvnw spring-boot:run`
3. `Client/.env`: copy from `Client/.env.example`
4. `cd Client` then `npm install` and `npm run dev`
