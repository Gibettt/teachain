// api/src/controllers/adminController.js


import { ethers } from "ethers";
import TeaTraceability from "../../abi/TeaTraceability.json" with { type: "json" };
import {
    RPC_URL,
    CONTRACT_ADDRESS,
    PRIVATE_KEY,
} from "../config/env.js";
import { getWalletForAddress } from "../services/roleWallets.js";

const CONTRACT_ABI = Array.isArray(TeaTraceability)
    ? TeaTraceability
    : TeaTraceability.abi;

if (!CONTRACT_ABI) {
    console.error("ERROR: TeaTraceability ABI tidak ditemukan.");
}

if (!RPC_URL || !CONTRACT_ADDRESS) {
    console.error("ENV RPC_URL / CONTRACT_ADDRESS belum lengkap.");
}

const provider = new ethers.JsonRpcProvider(RPC_URL);

// signer backend (owner) – dipakai utk grantRole dll
const backendSigner = new ethers.Wallet(PRIVATE_KEY, provider);
console.log("AdminController loaded, backend signer:", backendSigner.address);

// OPTIONAL: kalau kamu butuh contract dengan owner
const backendContract = new ethers.Contract(
    CONTRACT_ADDRESS,
    CONTRACT_ABI,
    backendSigner
);

// 1) TAMBAHKAN HELPER INI
function getReadContract() {
    // kontrak read-only
    return new ethers.Contract(CONTRACT_ADDRESS, CONTRACT_ABI, provider);
}

// ------------------------------------------------------------------
// GRANT ROLE  (dipanggil dari halaman admin untuk kasih role)
// ------------------------------------------------------------------
export async function grantRole(req, res) {
    try {
        const { account, roleName } = req.body;

        if (!account || !roleName) {
            return res.status(400).json({
                success: false,
                message: "account dan roleName wajib diisi",
            });
        }

        const tx = await backendContract.grantRole(account, roleName);
        console.log("grantRole tx.hash:", tx.hash);
        const receipt = await tx.wait();

        return res.json({
            success: true,
            txHash: tx.hash,
            blockNumber: receipt.blockNumber,
        });
    } catch (err) {
        console.error("grantRole error:", err);
        return res.status(500).json({
            success: false,
            message: "Gagal grant role",
            error: String(err.reason || err.message || err),
        });
    }
}

// ------------------------------------------------------------------
// PROPOSE TRANSFER
// HARUS SELALU DARI PLUCKING_ADDRESS (pemilik lot awal)
// ------------------------------------------------------------------
export const proposeTransfer = async (req, res) => {
    try {
        const { transferId, lotId, to } = req.body;
        console.log("proposeTransfer =>", transferId, lotId, to);

        if (!transferId || !lotId || !to) {
            return res.status(400).json({
                success: false,
                message: "transferId, lotId, dan to wajib diisi",
            });
        }

        // 2) BACA LOT DULU DARI KONTRAK (READ ONLY)
        const readContract = getReadContract();
        const lot = await readContract.lots(lotId);

        if (!lot.exists) {
            return res.status(400).json({
                success: false,
                message: "Lot tidak ditemukan di smart contract",
            });
        }

        // owner lot on-chain
        const actorAddress = lot.actor;
        console.log("lot.actor on-chain:", actorAddress);

        // 3) PAKAI signer SESUAI PEMILIK LOT
        const signer = getWalletForAddress(actorAddress);
        const writeContract = new ethers.Contract(
            CONTRACT_ADDRESS,
            CONTRACT_ABI,
            signer
        );

        const tx = await writeContract.proposeTransfer(transferId, lotId, to);
        console.log("proposeTransfer tx.hash:", tx.hash);
        const receipt = await tx.wait();

        return res.json({
            success: true,
            message: "Transfer berhasil diajukan",
            data: {
                txHash: tx.hash,
                blockNumber: receipt.blockNumber,
                status: receipt.status,
            },
        });
    } catch (err) {
        console.error("proposeTransfer error:", err);

        const reason =
            err.reason ||
            err.shortMessage ||
            err.message ||
            "Gagal mengajukan transfer";

        return res.status(500).json({
            success: false,
            message: reason,
        });
    }
};

// ------------------------------------------------------------------
// ACCEPT TRANSFER
// Dipanggil dari backend, tapi DISIGN oleh penerima (Withering/Rolling/...)

export async function acceptTransfer(req, res) {
    try {
        const { transferId } = req.body;
        console.log("acceptTransfer =>", transferId);

        // baca data transfer dari kontrak
        const t = await readContract.transfers(transferId);

        if (!t.exists) {
            return res.status(400).json({ message: "Transfer tidak ditemukan" });
        }

        // ambil wallet sesuai address penerima
        const signer = getWalletForAddress(t.to);
        console.log("acceptTransfer signer:", signer.address);

        const writeContract = new ethers.Contract(CONTRACT_ADDRESS, ABI, signer);

        const tx = await writeContract.acceptTransfer(transferId);
        console.log("acceptTransfer tx.hash:", tx.hash);
        const receipt = await tx.wait();
        console.log("acceptTransfer receipt:", {
            status: receipt.status,
            blockNumber: receipt.blockNumber,
        });

        return res.json({
            success: true,
            txHash: tx.hash,
            message: "Transfer berhasil diterima",
        });
    } catch (err) {
        console.error("acceptTransfer error:", err);
        return res.status(500).json({
            success: false,
            message: "Gagal terima transfer",
            error: String(err.reason || err.message || err),
        });
    }
}