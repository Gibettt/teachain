import { contract } from "../services/contract.js";

export async function getIncomingTransfers(req, res) {
    try {
        const address = req.params.address.toLowerCase();
        const all = await contract.queryFilter("TransferProposed");

        const incoming = [];

        for (const ev of all) {
            const { transferId, to } = ev.args;
            if (to.toLowerCase() === address) {
                incoming.push({
                    transferId,
                    lotId: ev.args.lotId,
                    from: ev.args.from,
                });
            }
        }

        return res.json(incoming);
    } catch (err) {
        console.error(err);
        res.status(500).json({ message: "Gagal memuat transfer masuk" });
    }
}
