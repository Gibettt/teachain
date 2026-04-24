import express from "express";
import {
    getAllBatches,
    getBatchById,
    getBatchSteps,
    scanBatch,
    createBatch,
    addStep,
} from "../controllers/batchController.js";

const router = express.Router();

// READ
router.get("/", getAllBatches);
router.get("/:id", getBatchById);
router.get("/:id/steps", getBatchSteps);

// SCAN (kalau mau scan lewat /batches/scan/:id)
router.get("/scan/:id", scanBatch);

// WRITE
router.post("/", createBatch);
router.post("/:id/steps", addStep);
router.post("/", createBatch);

export default router;
