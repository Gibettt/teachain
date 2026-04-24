
import prisma from "../libs/prisma.js";
import { ethers } from "ethers";
import teaAbi from "../../abi/TeaTraceability.json" with { type: "json" };
import {
    RPC_URL,
    CONTRACT_ADDRESS,
    PRIVATE_KEY,
    PLUCKING_ADDRESS,
    WITHERING_ADDRESS,
    ROLLING_ADDRESS,
    WRAPPING_HEAPING_ADDRESS,
    PARTIAL_OXIDATION_ADDRESS,
    OXIDATION_ADDRESS,
    FERMENTATION_ADDRESS,
    DRYING_ADDRESS,
    ROASTING_ADDRESS,
    AGING_ADDRESS,
    PRESSING_ADDRESS,
    PACKING_ADDRESS,
} from "../config/env.js";
import { getWalletForAddress } from "../services/roleWallets.js";

// Normalisasi ABI dari JSON
const ABI = Array.isArray(teaAbi) ? teaAbi : teaAbi.abi;

if (!ABI) {
    console.error("ERROR: TeaTraceability ABI tidak ditemukan.");
}

if (!RPC_URL || !PRIVATE_KEY || !CONTRACT_ADDRESS) {
    console.error("ENV tidak lengkap untuk batchController.");
}

// provider global, dipakai utk baca kontrak
const provider = new ethers.JsonRpcProvider(RPC_URL);

function getSignerForStep(stepType) {
    const name = (stepType || "").toLowerCase();

    if (name === "plucking") {
        return getWalletForAddress(PLUCKING_ADDRESS);
    }
    if (name === "withering") {
        return getWalletForAddress(WITHERING_ADDRESS);
    }
    if (name === "rolling") {
        return getWalletForAddress(ROLLING_ADDRESS);
    }

    throw new Error(`stepType / role belum dipetakan: ${stepType}`);
}

// Contract backend default (pakai PRIVATE_KEY di .env)
function getBackendContract() {
    const wallet = new ethers.Wallet(PRIVATE_KEY, provider);
    return new ethers.Contract(CONTRACT_ADDRESS, ABI, wallet);
}

// =========================
// READ ENDPOINTS
// =========================

export const getAllBatches = async (req, res) => {
    try {
        const batches = await prisma.batch.findMany({
            orderBy: { createdAt: "desc" },
        });

        res.json({ success: true, data: batches });
    } catch (err) {
        console.error("getAllBatches error:", err);
        res.status(500).json({ success: false, message: err.message });
    }
};

export const getBatchById = async (req, res) => {
    try {
        const batch = await prisma.batch.findUnique({
            where: { id: req.params.id },
        });

        if (!batch) {
            return res
                .status(404)
                .json({ success: false, message: "Batch tidak ditemukan" });
        }

        res.json({ success: true, data: batch });
    } catch (err) {
        console.error("getBatchById error:", err);
        res.status(500).json({ success: false, message: err.message });
    }
};

export const getBatchSteps = async (req, res) => {
    try {
        const steps = await prisma.step.findMany({
            where: { batchId: req.params.id },
            orderBy: { ts: "asc" },
        });

        res.json({ success: true, data: steps });
    } catch (err) {
        console.error("getBatchSteps error:", err);
        res.status(500).json({ success: false, message: err.message });
    }
};

export const scanBatch = async (req, res) => {
    try {
        const id = req.params.id;

        const batch = await prisma.batch.findUnique({
            where: { id },
        });

        if (!batch) {
            return res
                .status(404)
                .json({ success: false, message: "Batch tidak ditemukan" });
        }

        const steps = await prisma.step.findMany({
            where: { batchId: id },
            orderBy: { ts: "asc" },
        });

        res.json({
            success: true,
            data: {
                batch,
                steps,
            },
        });
    } catch (err) {
        console.error("scanBatch error:", err);
        res.status(500).json({ success: false, message: err.message });
    }
};

// =========================
// WRITE: CREATE BATCH
// =========================

export async function createBatch(req, res) {
    try {
        const { cid, lotId, parentIds = [], quantity } = req.body;
        console.log("[createBatch] body", req.body);

        const qty = BigInt(quantity);

        // createLot wajib dari role Plucking
        const signer = getWalletForAddress(PLUCKING_ADDRESS);
        const contract = new ethers.Contract(CONTRACT_ADDRESS, ABI, signer);

        const tx = await contract.createLot(
            lotId,
            qty,
            cid,
            parentIds
        );

        console.log("createLot tx.hash:", tx.hash);

        const receipt = await tx.wait();
        console.log("createLot receipt:", {
            status: receipt.status,
            blockNumber: receipt.blockNumber,
            gasUsed: receipt.gasUsed.toString(),
        });

        return res.json({
            success: true,
            message: "Berhasil create lot",
            data: {
                txHash: tx.hash,
                blockNumber: receipt.blockNumber,
            },
        });
    } catch (err) {
        console.error("createBatch error:", err);
        return res.status(500).json({
            success: false,
            message: "Gagal create lot",
            error: String(err.reason || err.shortMessage || err.message || err),
        });
    }
}

// =========================
// WRITE: ADD STEP (processLot)
// =========================

export const addStep = async (req, res) => {
    try {
        const batchId = req.params.id;
        const { stepType, cid, newLotId, quantity, isFinalStep } = req.body;

        if (!stepType) {
            return res
                .status(400)
                .json({ success: false, message: "stepType wajib diisi" });
        }

        let signer;
        try {
            signer = getSignerForStep(stepType);
        } catch (e) {
            console.error("getSignerForStep error:", e);
            return res.status(400).json({
                success: false,
                message: e.message || "Role untuk step ini belum diset",
            });
        }

        const contract = new ethers.Contract(CONTRACT_ADDRESS, ABI, signer);

        const qtyStr = quantity ?? "0";
        const finalQuantity = BigInt(qtyStr);

        const oldLotIds = [batchId];
        const finalNewLotId = newLotId || batchId;
        const ipfsHash = cid ?? "";
        const finalIsFinalStep = Boolean(isFinalStep);

        // ---------- DEBUG OWNER LOT SEBELUM processLot ----------
        const readContract = new ethers.Contract(CONTRACT_ADDRESS, ABI, provider);
        const lotDebug = await readContract.lots(batchId);
        console.log("processLot debug:", {
            batchId,
            stepType,
            signerAddress: signer.address,
            lotActor: lotDebug.actor,
            finished: lotDebug.finished,
        });
        // -------------------------------------------------------

        const tx = await contract.processLot(
            stepType,
            oldLotIds,
            finalNewLotId,
            finalQuantity,
            ipfsHash,
            finalIsFinalStep
        );

        console.log("processLot / addStep tx:", tx.hash);
        const receipt = await tx.wait();

        return res.json({
            success: true,
            message: "Berhasil proses lot",
            data: {
                txHash: tx.hash,
                status: receipt.status,
                blockNumber: receipt.blockNumber,
            },
        });
    } catch (err) {
        console.error("addStep / processLot error:", err);

        const reason =
            err.reason ||
            err.shortMessage ||
            err.message ||
            "Terjadi kesalahan saat menambah step";

        return res.status(400).json({
            success: false,
            message: reason,
        });
    }
};


