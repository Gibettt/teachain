import express from "express";
import cors from "cors";

import { checkRole } from "./src/controllers/rolesController.js";

// routes
import ipfsRoutes from "./routes/ipfs.js";
import batchRoutes from "./src/routes/batchRoutes.js";
import adminRoutes from "./src/routes/adminRoutes.js";
import txRoutes from "./src/routes/txRoutes.js";
import { scanBatch } from "./src/controllers/batchController.js";

// ambil provider+contract read-only dari 1 tempat
import { provider, contract } from "./src/services/contract.js";

const app = express();
app.use(cors());
app.use(express.json());

// routes
app.post("/roles/check", checkRole);
app.use("/tx", txRoutes);
app.use("/ipfs", ipfsRoutes);
app.use("/batches", batchRoutes);
app.use("/admin", adminRoutes);

app.get("/", (req, res) => res.json({ message: "Traceability API running..." }));
app.get("/scan/:id", scanBatch);

app.get("/transfers/incoming/:address", async (req, res) => {
    try {
        const { address } = req.params;
        const target = address.toLowerCase();

        const latest = await provider.getBlockNumber();
        const windowSize = 10;
        const fromBlock = latest >= (windowSize - 1) ? latest - (windowSize - 1) : 0;
        const toBlock = latest;

        const filter = contract.filters.TransferProposed(null, null, null, null);
        const events = await contract.queryFilter(filter, fromBlock, toBlock);

        const incoming = [];

        for (const ev of events) {
            const toAddr = ev.args.to;
            const fromAddr = ev.args.from;
            if (!toAddr || toAddr.toLowerCase() !== target) continue;

            const tx = await provider.getTransaction(ev.transactionHash);
            if (!tx) continue;

            const parsed = contract.interface.parseTransaction({ data: tx.data, value: tx.value });
            const transferId = parsed.args[0];
            const lotId = parsed.args[1];

            const t = await contract.transfers(transferId);
            if (!t.exists) continue;
            if (t.accepted) continue;

            incoming.push({ transferId, lotId, from: fromAddr, to: toAddr });
        }

        return res.json({ incoming });
    } catch (err) {
        console.error("Error /transfers/incoming:", err);
        return res.status(500).json({ incoming: [], error: "Gagal ambil transfer masuk" });
    }
});

const PORT = process.env.PORT || 5000;
app.listen(PORT, "0.0.0.0", () => {
  console.log(`API running at http://0.0.0.0:${PORT}`);
});
