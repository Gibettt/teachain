// src/controllers/txController.js
import { ethers } from "ethers";
import { contract, CONTRACT_ADDRESS } from "../services/contract.js";

// daftar step name yang kamu register di constructor (buat mapping bytes32 -> name)
const STEP_NAMES = [
    "Plucking",
    "Withering",
    "Rolling",
    "Wrapping/Heaping",
    "Partial oxidation",
    "Oxidation",
    "Fermentation",
    "Drying",
    "Roasting",
    "Aging",
    "Pressing",
    "Packing",
];

const STEP_HASH_TO_NAME = new Map(
    STEP_NAMES.map((name) => [
        ethers.keccak256(ethers.toUtf8Bytes(name)).toLowerCase(),
        name,
    ])
);

function okTx(data, message = "TX siap ditandatangani wallet") {
    return {
        success: true,
        message,
        data: { to: CONTRACT_ADDRESS, data, value: "0x0" },
    };
}

function bad(res, code, message) {
    return res.status(code).json({ success: false, message, data: null });
}

// --------------------
// ADMIN: grantRole
// body: { caller, account, roleName }
// --------------------
export async function buildGrantRoleTx(req, res) {
    try {
        const { caller, account, roleName } = req.body;
        if (!caller || !account || !roleName) return bad(res, 400, "caller, account, roleName wajib diisi");

        const owner = await contract.owner();
        if (owner.toLowerCase() !== String(caller).toLowerCase()) {
            return bad(res, 403, "Anda bukan admin (bukan owner kontrak)");
        }

        const data = contract.interface.encodeFunctionData("grantRole", [account, roleName]);
        return res.json(okTx(data));
    } catch (e) {
        return bad(res, 500, e.message || "Gagal build grantRole tx");
    }
}

// --------------------
// ADMIN: revokeRole
// body: { caller, account, roleName }
// --------------------
export async function buildRevokeRoleTx(req, res) {
    try {
        const { caller, account, roleName } = req.body;
        if (!caller || !account || !roleName) return bad(res, 400, "caller, account, roleName wajib diisi");

        const owner = await contract.owner();
        if (owner.toLowerCase() !== String(caller).toLowerCase()) {
            return bad(res, 403, "Anda bukan admin (bukan owner kontrak)");
        }

        const data = contract.interface.encodeFunctionData("revokeRole", [account, roleName]);
        return res.json(okTx(data));
    } catch (e) {
        return bad(res, 500, e.message || "Gagal build revokeRole tx");
    }
}

// --------------------
// ADMIN: transferOwnership (Ownable)
// body: { caller, newOwner }
// --------------------
export async function buildTransferOwnershipTx(req, res) {
    try {
        const { caller, newOwner } = req.body;
        if (!caller || !newOwner) return bad(res, 400, "caller, newOwner wajib diisi");

        const owner = await contract.owner();
        if (owner.toLowerCase() !== String(caller).toLowerCase()) {
            return bad(res, 403, "Anda bukan admin (bukan owner kontrak)");
        }

        const data = contract.interface.encodeFunctionData("transferOwnership", [newOwner]);
        return res.json(okTx(data));
    } catch (e) {
        return bad(res, 500, e.message || "Gagal build transferOwnership tx");
    }
}

// --------------------
// proposeTransfer
// body: { caller, transferId, lotId, to }
// validasi cepat: lot.exists & lot.actor==caller
// --------------------
export async function buildProposeTransferTx(req, res) {
    try {
        const { caller, transferId, lotId, to } = req.body;
        if (!caller || !transferId || !lotId || !to) {
            return bad(res, 400, "caller, transferId, lotId, to wajib diisi");
        }

        const lot = await contract.lots(lotId);
        if (!lot?.exists) return bad(res, 400, "Lot tidak ditemukan di smart contract");
        if (String(lot.actor).toLowerCase() !== String(caller).toLowerCase()) {
            return bad(res, 403, "Anda bukan pemilik lot ini (actor berbeda)");
        }
        if (lot.finished) return bad(res, 400, "Lot sudah finished, tidak bisa propose transfer");

        const data = contract.interface.encodeFunctionData("proposeTransfer", [transferId, lotId, to]);
        return res.json(okTx(data));
    } catch (e) {
        return bad(res, 500, e.message || "Gagal build proposeTransfer tx");
    }
}

// --------------------
// acceptTransfer
// body: { caller, transferId }
// validasi cepat: t.exists & t.to==caller & !t.accepted
// --------------------
export async function buildAcceptTransferTx(req, res) {
    try {
        const { caller, transferId } = req.body;
        if (!caller || !transferId) return bad(res, 400, "caller, transferId wajib diisi");

        const t = await contract.transfers(transferId);
        if (!t?.exists) return bad(res, 400, "Transfer tidak ditemukan");
        if (t.accepted) return bad(res, 400, "Transfer sudah accepted");
        if (String(t.to).toLowerCase() !== String(caller).toLowerCase()) {
            return bad(res, 403, "Anda bukan penerima transfer ini");
        }

        const data = contract.interface.encodeFunctionData("acceptTransfer", [transferId]);
        return res.json(okTx(data));
    } catch (e) {
        return bad(res, 500, e.message || "Gagal build acceptTransfer tx");
    }
}

// --------------------
// createLot
// body: { caller, lotId, quantity, ipfsHash, parentIds }
// validasi cepat: parentIds harus []
// --------------------
export async function buildCreateLotTx(req, res) {
    try {
        const { caller, lotId, quantity, ipfsHash, parentIds } = req.body;
        if (!caller || !lotId || quantity == null || !ipfsHash || !Array.isArray(parentIds)) {
            return bad(res, 400, "caller, lotId, quantity, ipfsHash, parentIds wajib diisi");
        }
        if (parentIds.length > 0) return bad(res, 400, "Plucking lot tidak boleh punya parentIds");

        // optional: cek role Plucking
        const ok = await contract.hasRole(caller, "Plucking");
        if (!ok) return bad(res, 403, "Anda tidak punya role Plucking");

        const qty = typeof quantity === "string" ? BigInt(quantity) : BigInt(quantity);
        const data = contract.interface.encodeFunctionData("createLot", [lotId, qty, ipfsHash, parentIds]);
        return res.json(okTx(data));
    } catch (e) {
        return bad(res, 500, e.message || "Gagal build createLot tx");
    }
}

// --------------------
// processLot
// body: { caller, processName, oldLotIds, newLotId, newQuantity, ipfsHash, isFinalStep }
// --------------------
export async function buildProcessLotTx(req, res) {
    try {
        const { caller, processName, oldLotIds, newLotId, newQuantity, ipfsHash, isFinalStep } = req.body;

        if (!caller || !processName || !Array.isArray(oldLotIds) || oldLotIds.length === 0 ||
            !newLotId || newQuantity == null || !ipfsHash || typeof isFinalStep !== "boolean") {
            return bad(res, 400, "caller, processName, oldLotIds[], newLotId, newQuantity, ipfsHash, isFinalStep wajib diisi");
        }

        // optional: cek role sesuai processName
        const ok = await contract.hasRole(caller, processName);
        if (!ok) return bad(res, 403, `Anda tidak punya role untuk processName: ${processName}`);

        // optional: cek ownership old lots
        for (const id of oldLotIds) {
            const L = await contract.lots(id);
            if (!L?.exists) return bad(res, 400, `Old lot not found: ${id}`);
            if (String(L.actor).toLowerCase() !== String(caller).toLowerCase()) return bad(res, 403, `Bukan owner old lot: ${id}`);
            if (L.finished) return bad(res, 400, `Old lot sudah finished: ${id}`);
        }

        const qty = typeof newQuantity === "string" ? BigInt(newQuantity) : BigInt(newQuantity);

        const data = contract.interface.encodeFunctionData("processLot", [
            processName,
            oldLotIds,
            newLotId,
            qty,
            ipfsHash,
            isFinalStep,
        ]);

        return res.json(okTx(data));
    } catch (e) {
        return bad(res, 500, e.message || "Gagal build processLot tx");
    }
}

// --------------------
// READ: valid steps
// GET /tx/valid-steps
// contract.getValidSteps() returns bytes32[]
// --------------------
export async function getValidSteps(req, res) {
    try {
        const hashes = await contract.getValidSteps(); // bytes32[]
        const list = hashes.map((h) => {
            const key = String(h).toLowerCase();
            return { hash: h, name: STEP_HASH_TO_NAME.get(key) || null };
        });

        return res.json({
            success: true,
            message: "OK",
            data: list,
        });
    } catch (e) {
        return bad(res, 500, e.message || "Gagal getValidSteps");
    }
}

// --------------------
// READ: hasRole
// POST /tx/has-role body { address, roleName }
// --------------------
export async function hasRoleCall(req, res) {
    try {
        const { address, roleName } = req.body;
        if (!address || !roleName) return bad(res, 400, "address, roleName wajib diisi");

        const has = await contract.hasRole(address, roleName);
        return res.json({
            success: true,
            message: "OK",
            data: { has },
        });
    } catch (e) {
        return bad(res, 500, e.message || "Gagal hasRole call");
    }
}
