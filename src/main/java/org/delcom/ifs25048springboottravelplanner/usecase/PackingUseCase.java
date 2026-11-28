package org.delcom.ifs25048springboottravelplanner.usecase;

import org.delcom.ifs25048springboottravelplanner.domain.exception.*;
import org.delcom.ifs25048springboottravelplanner.domain.repository.IPackingRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

public final class PackingUseCase {
    private final TripUseCase trips;
    private final IPackingRepository repo;
    public PackingUseCase(TripUseCase trips,IPackingRepository repo){this.trips=Objects.requireNonNull(trips);this.repo=Objects.requireNonNull(repo);}
    public record Snapshot(String revision,List<String> items,Set<Integer> checked){
        public Snapshot { items=List.copyOf(items); checked=Set.copyOf(checked); }
        public int total(){return items.size();}
        public int done(){return checked.size();}
        public double fraction(){return total()==0?0.0:(double)done()/total();}
    }
    public Snapshot load(Long actor,Long id) throws DomainException {
        String source=trips.find(actor,id).packingList();
        List<String> items=parse(source);String rev=revision(items);
        Set<Integer> valid=new HashSet<>(repo.checked(id,rev));valid.removeIf(i->i<0||i>=items.size());
        return new Snapshot(rev,items,valid);
    }
    public Snapshot setChecked(Long actor,Long id,String expected,int index,boolean value)throws DomainException{
        Snapshot current=load(actor,id);validateRevision(current,expected);
        if(index<0||index>=current.total())throw new ValidationException("Packing item not found.");
        repo.setChecked(id,current.revision(),index,value);return load(actor,id);
    }
    public Snapshot reset(Long actor,Long id,String expected)throws DomainException{
        Snapshot current=load(actor,id);validateRevision(current,expected);
        repo.reset(id,current.revision());return load(actor,id);
    }
    private static void validateRevision(Snapshot s,String expected)throws ValidationException{
        if(!s.revision().equals(expected))throw new ValidationException("Packing list changed. Reload the checklist.");
    }
    static List<String> parse(String text){
        if(text==null||text.isBlank())return List.of();
        return text.lines().map(String::strip).filter(s->!s.isEmpty()).toList();
    }
    private static String revision(List<String> items){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(String.join("\n",items).getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
}
