# Course App frontend

Use Node 20.19+ or 22.12+ and npm. Run npm ci after cloning, then npm run dev. Open http://localhost:5173.

Use fetch with relative URLs such as /api/courses. Vite strips /api and forwards requests to http://localhost:8080 during development. Configure the equivalent proxy in production and serve index.html for client routes.

Run npm run lint and npm run build before release. Preview dist with npm run preview. Format source with npx prettier --write src.

## Finding frontend code

Start in src/main.tsx for startup and global CSS. Open src/app/App.tsx for routes.

| Under src/ | What lives here |
| --- | --- |
| features/home | Landing page, catalog preview and FAQ |
| features/auth | Sign-in and registration screens |
| features/account | Account settings |
| features/courses | Course library, details, artwork and course data |
| features/learning | My Learning, video player and enrollment data |
| features/quizzes | Quiz list, attempts and API |
| features/certificates | Certificates and API |
| shared/layout | Public header, footer, logo, Reveal and landing.css used across pages |
| shared/components | Reusable artwork and print components |
| shared/session.ts | Session state, authentication and apiFetch |

Keep page components, styles and data helpers together in their feature folder. Put reusable UI in shared/components.
