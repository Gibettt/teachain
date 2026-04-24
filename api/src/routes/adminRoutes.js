// src/routes/adminRoutes.js
import express from "express";
import { getIncomingTransfers } from "../controllers/transferController.js";

const router = express.Router();

// Notif incoming transfer (read-only)
router.get("/incoming/:address", getIncomingTransfers);

export default router;
