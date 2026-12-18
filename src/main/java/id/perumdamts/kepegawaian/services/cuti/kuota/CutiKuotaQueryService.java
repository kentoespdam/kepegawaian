package id.perumdamts.kepegawaian.services.cuti.kuota;

import id.perumdamts.kepegawaian.dto.cuti.kuota.CutiKuotaPegawaiResponse;
import id.perumdamts.kepegawaian.dto.cuti.kuota.CutiKuotaRequest;
import id.perumdamts.kepegawaian.dto.cuti.kuota.CutiKuotaResponse;
import id.perumdamts.kepegawaian.dto.cuti.kuota.CutiKuotaSisa;
import id.perumdamts.kepegawaian.repositories.cuti.jooq.CutiKuotaQueryRepository;
import id.perumdamts.kepegawaian.services.cuti.CutiOwnershipService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CutiKuotaQueryService {
    private final CutiKuotaQueryRepository queryRepository;
    private final CutiOwnershipService ownershipService;

    public CutiKuotaPegawaiResponse findIndex(CutiKuotaRequest request) {
        return queryRepository.pageQueryWithPreviousYear(request);
    }

    public CutiKuotaResponse findById(Long id) {
        return queryRepository.getById(id);
    }

    public CutiKuotaSisa findByPegawai(Long pegawaiId, Integer tahun) {
        ownershipService.assertOwns(pegawaiId);
        return queryRepository.findByPegawai(pegawaiId, tahun);
    }
}
