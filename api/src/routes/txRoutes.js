// src/routes/txRoutes.js
import express from "express";
import {
    buildGrantRoleTx,
    buildRevokeRoleTx,
    buildTransferOwnershipTx,
    buildProposeTransferTx,
    buildAcceptTransferTx,
    buildCreateLotTx,
    buildProcessLotTx,
    getValidSteps,     // <- sesuai export kamu
    hasRoleCall,       // <- sesuai export kamu
} from "../controllers/txController.js";

const router = express.Router();

// WRITE TX (ditandatangani di HP)
router.post("/grant-role", buildGrantRoleTx);
router.post("/revoke-role", buildRevokeRoleTx);
router.post("/transfer-ownership", buildTransferOwnershipTx);

router.post("/propose-transfer", buildProposeTransferTx);
router.post("/accept-transfer", buildAcceptTransferTx);

router.post("/create-lot", buildCreateLotTx);
router.post("/process-lot", buildProcessLotTx);

// READ-ONLY (opsional)
router.get("/valid-steps", getValidSteps);
router.post("/has-role", hasRoleCall);

export default router;
