const openApiSpec = {
  openapi: "3.0.3",
  info: {
    title: "Tiger Sports Padel Booking API",
    description: "Production REST API for Tiger Sports 24/7 Padel Court Bookings, Memberships, Packages, and Administration.",
    version: "1.0.0",
    contact: {
      name: "Tiger Sports Operations",
      email: "support@tigersports.mw"
    }
  },
  servers: [
    {
      url: "/api",
      description: "Production API Base URL"
    }
  ],
  components: {
    securitySchemes: {
      bearerAuth: {
        type: "http",
        scheme: "bearer",
        bearerFormat: "JWT",
        description: "JWT token received from /api/auth/login or /api/admin/auth/login"
      }
    }
  },
  paths: {
    "/auth/register": {
      post: {
        summary: "Customer Registration",
        tags: ["Customer Auth"],
        requestBody: {
          required: true,
          content: {
            "application/json": {
              example: {
                fullName: "Chimwemwe Phiri",
                phone: "+265998765432",
                email: "chimwemwe@gmail.com",
                password: "optionalPassword123"
              }
            }
          }
        },
        responses: {
          "201": { description: "Registered successfully with JWT token" }
        }
      }
    },
    "/auth/login": {
      post: {
        summary: "Customer Login",
        tags: ["Customer Auth"],
        requestBody: {
          required: true,
          content: {
            "application/json": {
              example: {
                phone: "+265998765432",
                password: "optionalPassword123"
              }
            }
          }
        },
        responses: {
          "200": { description: "Authenticated successfully" }
        }
      }
    },
    "/customer/me": {
      get: {
        summary: "Get Customer Profile & Active Balances",
        tags: ["Customer Auth"],
        security: [{ bearerAuth: [] }],
        parameters: [
          { name: "phone", in: "query", schema: { type: "string" }, description: "Optional phone number lookup" }
        ],
        responses: {
          "200": { description: "Profile, active membership tier, and package session balance" }
        }
      }
    },
    "/courts": {
      get: {
        summary: "List Courts",
        tags: ["Courts & Availability"],
        description: "Returns all 3 padel courts (Courts 1 & 2 Covered, Court 3 Open Sky).",
        responses: {
          "200": { description: "List of courts" }
        }
      }
    },
    "/availability": {
      get: {
        summary: "24/7 Court Availability Matrix",
        tags: ["Courts & Availability"],
        parameters: [
          { name: "date", in: "query", required: true, schema: { type: "string", example: "2026-10-01" }, description: "Date YYYY-MM-DD" },
          { name: "court_id", in: "query", schema: { type: "string", example: "court-1" }, description: "Optional specific court ID" }
        ],
        responses: {
          "200": { description: "48 thirty-minute slots per court (00:00 to 23:30) with peak and availability flags" }
        }
      }
    },
    "/pricing/calculate": {
      post: {
        summary: "Calculate Booking Price",
        tags: ["Pricing & Bookings"],
        description: "Itemizes daytime and evening hours (17:00 split), add-ons, and active membership discount.",
        requestBody: {
          required: true,
          content: {
            "application/json": {
              example: {
                courtId: "court-1",
                date: "2026-10-01",
                startTime: "16:00",
                durationHours: 2.0,
                racketRentals: 2,
                wilsonBallCans: 1,
                customerPhone: "+265998765432"
              }
            }
          }
        },
        responses: {
          "200": { description: "Full price breakdown in MWK" }
        }
      }
    },
    "/bookings": {
      post: {
        summary: "Create Court Booking",
        tags: ["Pricing & Bookings"],
        description: "Validates duration >= 1h, checks double-booking, applies membership perks, deducts package sessions or marks pending verification.",
        requestBody: {
          required: true,
          content: {
            "application/json": {
              example: {
                courtId: "court-1",
                date: "2026-10-01",
                startTime: "17:00",
                durationHours: 1.5,
                customerName: "Chimwemwe Phiri",
                customerPhone: "+265998765432",
                paymentMethod: "ONLINE",
                paymentCarrier: "AIRTEL",
                racketRentals: 0,
                wilsonBallCans: 0
              }
            }
          }
        },
        responses: {
          "201": { description: "Booking confirmed" },
          "409": { description: "Double-booking slot conflict" }
        }
      }
    },
    "/bookings/{id}/proof": {
      post: {
        summary: "Upload Mobile Money Payment Proof",
        tags: ["Pricing & Bookings"],
        parameters: [
          { name: "id", in: "path", required: true, schema: { type: "string" }, description: "Booking ID" }
        ],
        requestBody: {
          required: true,
          content: {
            "multipart/form-data": {
              schema: {
                type: "object",
                properties: {
                  file: { type: "string", format: "binary" }
                }
              }
            }
          }
        },
        responses: {
          "200": { description: "Payment proof attached" }
        }
      }
    },
    "/bookings/my": {
      get: {
        summary: "Get Customer Bookings",
        tags: ["Pricing & Bookings"],
        parameters: [
          { name: "phone", in: "query", schema: { type: "string" }, description: "Customer phone number" }
        ],
        responses: {
          "200": { description: "Customer booking list" }
        }
      }
    },
    "/packages": {
      get: {
        summary: "List Prepaid Packages",
        tags: ["Packages & Memberships"],
        responses: { "200": { description: "List of prepaid package tiers" } }
      }
    },
    "/packages/purchase": {
      post: {
        summary: "Purchase Prepaid Package",
        tags: ["Packages & Memberships"],
        requestBody: {
          required: true,
          content: {
            "application/json": {
              example: {
                packageId: "club-10",
                customerName: "Chimwemwe Phiri",
                customerPhone: "+265998765432",
                paymentMethod: "ONLINE"
              }
            }
          }
        },
        responses: { "201": { description: "Package created and hours credited" } }
      }
    },
    "/memberships": {
      get: {
        summary: "List Membership Tiers",
        tags: ["Packages & Memberships"],
        responses: { "200": { description: "Tiers: Guest, Play, Club, Elite Pro" } }
      }
    },
    "/memberships/subscribe": {
      post: {
        summary: "Subscribe or Renew Membership",
        tags: ["Packages & Memberships"],
        requestBody: {
          required: true,
          content: {
            "application/json": {
              example: {
                tierId: "club",
                phone: "+265998765432",
                fullName: "Chimwemwe Phiri",
                paymentMethod: "ONLINE"
              }
            }
          }
        },
        responses: { "200": { description: "Membership activated" } }
      }
    },
    "/events": {
      get: {
        summary: "List Club Events",
        tags: ["Events"],
        responses: { "200": { description: "Club tournaments, clinics, and socials" } }
      }
    },
    "/admin/auth/login": {
      post: {
        summary: "Staff Login",
        tags: ["Admin"],
        requestBody: {
          required: true,
          content: {
            "application/json": {
              example: {
                username: "admin",
                password: "tigeradmin2026!"
              }
            }
          }
        },
        responses: { "200": { description: "Staff JWT token" } }
      }
    },
    "/admin/stats": {
      get: {
        summary: "Admin Dashboard Metrics",
        tags: ["Admin"],
        security: [{ bearerAuth: [] }],
        parameters: [{ name: "date", in: "query", schema: { type: "string" } }],
        responses: { "200": { description: "Revenue, booking counts, pending count" } }
      }
    },
    "/admin/bookings/{id}/verify": {
      post: {
        summary: "Approve Payment Proof",
        tags: ["Admin"],
        security: [{ bearerAuth: [] }],
        parameters: [{ name: "id", in: "path", required: true, schema: { type: "string" } }],
        responses: { "200": { description: "Booking marked as PAID" } }
      }
    },
    "/admin/bookings/{id}/reject": {
      post: {
        summary: "Reject Payment Proof",
        tags: ["Admin"],
        security: [{ bearerAuth: [] }],
        parameters: [{ name: "id", in: "path", required: true, schema: { type: "string" } }],
        requestBody: {
          content: {
            "application/json": {
              example: { reason: "Transaction ID not found on Airtel Money statement." }
            }
          }
        },
        responses: { "200": { description: "Booking rejected and slot released" } }
      }
    },
    "/admin/bookings/{id}/cancel": {
      post: {
        summary: "Cancel Booking",
        tags: ["Admin"],
        security: [{ bearerAuth: [] }],
        parameters: [{ name: "id", in: "path", required: true, schema: { type: "string" } }],
        responses: { "200": { description: "Cancelled and package hours restored" } }
      }
    },
    "/admin/bookings/walk-in": {
      post: {
        summary: "Create Walk-In / Phone Booking",
        tags: ["Admin"],
        security: [{ bearerAuth: [] }],
        requestBody: {
          required: true,
          content: {
            "application/json": {
              example: {
                courtId: "court-1",
                date: "2026-10-01",
                startTime: "18:00",
                durationHours: 1.5,
                customerName: "Walk-in Guest",
                customerPhone: "+265881234567",
                paymentMethod: "VENUE",
                isPaid: true
              }
            }
          }
        },
        responses: { "201": { description: "Walk-in booking created" } }
      }
    },
    "/admin/export/csv": {
      get: {
        summary: "Export Day Bookings CSV",
        tags: ["Admin"],
        security: [{ bearerAuth: [] }],
        description: "Generates CSV formatted with columns: Date, Customer, Phone, Hours, Court, Court Type, Day Type, Time Slot, Add-ons, Total Net, Paid Online, Pay At Venue, Status, Payment Proof, Ref, Package Hours",
        parameters: [{ name: "date", in: "query", schema: { type: "string", example: "2026-10-01" } }],
        responses: {
          "200": {
            description: "CSV file attachment",
            content: { "text/csv": {} }
          }
        }
      }
    }
  }
};

function renderSwaggerHtml(specUrl = '/api/openapi.json') {
  return `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <title>Tiger Sports Padel API — Production Documentation</title>
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <link rel="stylesheet" type="text/css" href="https://cdn.jsdelivr.net/npm/swagger-ui-dist@5/swagger-ui.css" />
  <link rel="icon" type="image/png" href="https://img.icons8.com/fluency/48/tennis.png" />
  <style>
    body {
      margin: 0;
      padding: 0;
      background: #141414;
      color: #ffffff;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
    }
    .top-hero {
      background: linear-gradient(135deg, #1f0708 0%, #141414 100%);
      border-bottom: 2px solid #E2262B;
      padding: 24px 32px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 16px;
    }
    .brand-title {
      font-size: 26px;
      font-weight: 900;
      letter-spacing: 1.5px;
      display: flex;
      align-items: center;
      gap: 12px;
    }
    .brand-title span.red {
      color: #E2262B;
    }
    .badge {
      background: #E2262B;
      color: #fff;
      font-size: 11px;
      font-weight: 800;
      padding: 4px 8px;
      border-radius: 6px;
      letter-spacing: 1px;
    }
    .spec-links a {
      color: #FF5257;
      text-decoration: none;
      font-weight: 700;
      font-size: 14px;
      margin-left: 16px;
      border: 1px solid #383838;
      padding: 6px 12px;
      border-radius: 8px;
      background: #242424;
      transition: all 0.2s ease;
    }
    .spec-links a:hover {
      background: #E2262B;
      color: #fff;
      border-color: #E2262B;
    }
    /* Swagger UI Dark Mode Adjustments */
    .swagger-ui {
      filter: invert(88%) hue-rotate(180deg);
    }
    .swagger-ui .topbar { display: none !important; }
    .swagger-ui .info { margin: 20px 0; }
  </style>
</head>
<body>
  <div class="top-hero">
    <div class="brand-title">
      <span class="red">TIGER SPORTS</span> PADEL API
      <span class="badge">24/7 PRODUCTION BACKEND</span>
    </div>
    <div class="spec-links">
      <a href="/api/openapi.json" target="_blank">OpenAPI JSON</a>
      <a href="/api/courts" target="_blank">Courts API</a>
      <a href="/api/admin/rates" target="_blank">Rate Rules</a>
    </div>
  </div>
  <div id="swagger-ui"></div>
  <script src="https://cdn.jsdelivr.net/npm/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
  <script src="https://cdn.jsdelivr.net/npm/swagger-ui-dist@5/swagger-ui-standalone-preset.js"></script>
  <script>
    window.onload = function() {
      SwaggerUIBundle({
        url: "${specUrl}",
        dom_id: '#swagger-ui',
        deepLinking: true,
        presets: [
          SwaggerUIBundle.presets.apis,
          SwaggerUIStandalonePreset
        ],
        layout: "BaseLayout"
      });
    };
  </script>
</body>
</html>`;
}

module.exports = {
  openApiSpec,
  renderSwaggerHtml
};
